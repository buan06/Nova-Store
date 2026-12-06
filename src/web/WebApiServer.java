package web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import model.DonHang;
import model.DongHang;
import model.KetQua;
import model.SanPham;
/** HTTP gateway for the browser UI. Authentication is a lightweight classroom demo. */
public class WebApiServer {
    private static final int HTTP_PORT = 8081;
    private static final String TCP_HOST = "127.0.0.1";
    private static final int TCP_PORT = 5000;
    private static final Path WEB_ROOT = Paths.get("web").toAbsolutePath().normalize();
    private static final String DB_URL = System.getenv().getOrDefault("DB_URL", "jdbc:mysql://localhost:3306/novastore?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh");
    private static final String DB_USER = System.getenv().getOrDefault("DB_USER", "root");
    private static final String DB_PASSWORD = System.getenv().getOrDefault("DB_PASSWORD", "");
    private static final Map<String, User> SESSIONS = new ConcurrentHashMap<>();
    private static final SecureRandom RANDOM = new SecureRandom();

    private record User(String username, String displayName, String passwordHash, String role, String emailOrPhone) {}

    public static void start() throws IOException {
        initDatabase();
        HttpServer http = HttpServer.create(new InetSocketAddress(HTTP_PORT), 0);
        http.createContext("/api/auth/login", WebApiServer::handleLogin);
        http.createContext("/api/auth/register", WebApiServer::handleRegister);
        http.createContext("/api/auth/logout", WebApiServer::handleLogout);
        http.createContext("/api/auth/me", WebApiServer::handleMe);
        http.createContext("/api/admin/overview", WebApiServer::handleAdminOverview);
        http.createContext("/api/products", WebApiServer::handleProducts);
        http.createContext("/api/orders", WebApiServer::handleOrders);
        http.createContext("/", WebApiServer::handleStatic);
        http.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(12));
        http.start();
        System.out.println("Giao dien web: http://localhost:" + HTTP_PORT);
        System.out.println("Tai khoan admin demo: admin / Admin@123");
    }

    private static Connection db() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    private static void initDatabase() {
        try {
            // Dang ky driver tu file mysql-connector-j trong classpath.
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Khong tim thay MySQL JDBC Driver. Hay dat mysql-connector-j-9.5.0.jar trong thu muc lib va chay voi classpath lib/*.", e);
        }
        try (Connection c = db(); Statement st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS users (" +
                    "id BIGINT PRIMARY KEY AUTO_INCREMENT," +
                    "username VARCHAR(24) NOT NULL UNIQUE," +
                    "display_name VARCHAR(120) NOT NULL," +
                    "email VARCHAR(190) NULL UNIQUE," +
                    "phone VARCHAR(20) NULL UNIQUE," +
                    "password_hash VARCHAR(255) NOT NULL," +
                    "role ENUM('ADMIN','CUSTOMER') NOT NULL DEFAULT 'CUSTOMER'," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
                    st.executeUpdate(
    "CREATE TABLE IF NOT EXISTS order_stats (" +
    "order_code VARCHAR(80) PRIMARY KEY," +
    "customer_name VARCHAR(120) NOT NULL," +
    "accepted BOOLEAN NOT NULL," +
    "total_amount DECIMAL(15,2) NOT NULL DEFAULT 0," +
    "message TEXT," +
    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
);
            try (PreparedStatement q = c.prepareStatement("SELECT id FROM users WHERE username=?")) {
                q.setString(1, "admin");
                try (ResultSet rs = q.executeQuery()) {
                    if (!rs.next()) {
                        try (PreparedStatement ins = c.prepareStatement("INSERT INTO users(username,display_name,password_hash,role) VALUES(?,?,?,'ADMIN')")) {
                            ins.setString(1, "admin"); ins.setString(2, "Chủ cửa hàng"); ins.setString(3, hash("Admin@123")); ins.executeUpdate();
                        }
                    }
                }
            }
            System.out.println("Đã kết nối MySQL: novastore / users");
            System.out.println("Tài khoản chủ cửa hàng mặc định: admin / Admin@123");
        } catch (SQLException e) {
            throw new IllegalStateException("Không kết nối được MySQL. Hãy bật MySQL trong XAMPP và chạy sql/novastore.sql. Chi tiết: " + e.getMessage(), e);
        }
    }

    private static User findUser(String identity) throws SQLException {
        String sql = "SELECT username,display_name,password_hash,role,COALESCE(email,phone) AS contact FROM users WHERE username=? OR email=? OR phone=? LIMIT 1";
        try (Connection c=db(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setString(1, identity); ps.setString(2, identity); ps.setString(3, identity);
            try (ResultSet rs=ps.executeQuery()) {
                if (!rs.next()) return null;
                return new User(rs.getString("username"),rs.getString("display_name"),rs.getString("password_hash"),rs.getString("role"),rs.getString("contact"));
            }
        }
    }

    private static void handleRegister(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) { sendJson(ex,405,"{\"error\":\"Method not allowed\"}"); return; }
        String body = body(ex); String username = jsonString(body,"username"); String password = jsonString(body,"password"); String name = jsonString(body,"displayName");
        String contact = jsonString(body,"emailOrPhone");
        if (username == null || !username.matches("[A-Za-z0-9_]{4,24}")) { sendJson(ex,400,"{\"error\":\"Tên đăng nhập phải dài 4-24 ký tự, chỉ gồm chữ không dấu, số hoặc dấu gạch dưới (_). Ví dụ: nhakhach06\"}"); return; }
        if (password == null || password.length() < 6) { sendJson(ex,400,"{\"error\":\"Mật khẩu cần ít nhất 6 ký tự\"}"); return; }
        if (name == null || name.isBlank()) { sendJson(ex,400,"{\"error\":\"Vui lòng nhập họ tên\"}"); return; }
        if (contact == null || contact.isBlank()) { sendJson(ex,400,"{\"error\":\"Vui lòng nhập email hoặc số điện thoại\"}"); return; }
        contact = contact.trim();
        String contactLower = contact.toLowerCase(Locale.ROOT);
        boolean validEmail = contactLower.matches("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$");
        boolean validPhone = contact.matches("^(\\+?84|0)(3|5|7|8|9)[0-9]{8}$");
        if (!validEmail && !validPhone) { sendJson(ex,400,"{\"error\":\"Email không hợp lệ hoặc số điện thoại Việt Nam không hợp lệ\"}"); return; }
        final String normalizedContact = validEmail ? contactLower : contact;
        String normalizedUsername = username.toLowerCase(Locale.ROOT);
        boolean isEmail = normalizedContact.contains("@");
        String sql = "INSERT INTO users(username,display_name,email,phone,password_hash,role) VALUES(?,?,?,?,?,'CUSTOMER')";
        try (Connection c=db(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setString(1, normalizedUsername); ps.setString(2, name.trim());
            if (isEmail) { ps.setString(3, normalizedContact); ps.setNull(4, Types.VARCHAR); }
            else { ps.setNull(3, Types.VARCHAR); ps.setString(4, normalizedContact); }
            ps.setString(5, hash(password)); ps.executeUpdate();
            User user = findUser(normalizedUsername);
            sendJson(ex,201,sessionJson(user));
        } catch (SQLIntegrityConstraintViolationException e) {
            sendJson(ex,409,"{\"error\":\"Tên đăng nhập, email hoặc số điện thoại đã được sử dụng\"}");
        } catch (SQLException e) {
            sendJson(ex,503,"{\"error\":\"Không thể lưu tài khoản vào MySQL: "+escape(e.getMessage())+"\"}");
        }
    }
    private static void handleLogin(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) { sendJson(ex,405,"{\"error\":\"Method not allowed\"}"); return; }
        String body=body(ex), username=jsonString(body,"username"), password=jsonString(body,"password");
        User user=null;
        try { if (username != null) user=findUser(username.trim().toLowerCase(Locale.ROOT)); }
        catch (SQLException e) { sendJson(ex,503,"{\"error\":\"Không thể truy vấn MySQL\"}"); return; }
        if(user==null || password==null || !verifyPassword(password,user.passwordHash())) { sendJson(ex,401,"{\"error\":\"Tên đăng nhập, email/số điện thoại hoặc mật khẩu không đúng\"}"); return; }
        sendJson(ex,200,sessionJson(user));
    }
    private static String sessionJson(User user) {
        byte[] bytes=new byte[32]; RANDOM.nextBytes(bytes); String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); SESSIONS.put(token,user);
        return "{\"token\":\""+token+"\",\"username\":\""+escape(user.username())+"\",\"displayName\":\""+escape(user.displayName())+"\",\"role\":\""+user.role()+"\"}";
    }
    private static void handleMe(HttpExchange ex) throws IOException { User u=auth(ex); if(u==null){sendJson(ex,401,"{\"error\":\"Chưa đăng nhập\"}");return;} sendJson(ex,200,"{\"username\":\""+escape(u.username())+"\",\"displayName\":\""+escape(u.displayName())+"\",\"role\":\""+u.role()+"\"}"); }
    private static void handleLogout(HttpExchange ex) throws IOException { String token=token(ex); if(token!=null) SESSIONS.remove(token); sendJson(ex,200,"{\"ok\":true}"); }
    private static void handleAdminOverview(HttpExchange ex) throws IOException {
    User u = auth(ex);

    if (u == null || !"ADMIN".equals(u.role())) {
        sendJson(ex, 403,
            "{\"error\":\"Chỉ tài khoản quản trị mới được truy cập\"}");
        return;
    }

    List<SanPham> products = fetchProducts();

    if (products == null) {
        sendJson(ex, 503,
            "{\"error\":\"Không kết nối được máy chủ bán hàng\"}");
        return;
    }

    int sku = products.size();

    int stock = products.stream()
        .mapToInt(SanPham::getSoLuongTon)
        .sum();

    long lowStock = products.stream()
        .filter(p -> p.getSoLuongTon() <= 5)
        .count();

    long orderCount = 0;
    long accepted = 0;
    long rejected = 0;
    BigDecimal revenue = BigDecimal.ZERO;

    String sql =
        "SELECT COUNT(*) AS total, " +
        "COALESCE(SUM(CASE WHEN accepted = 1 THEN 1 ELSE 0 END), 0) AS accepted, " +
        "COALESCE(SUM(CASE WHEN accepted = 0 THEN 1 ELSE 0 END), 0) AS rejected, " +
        "COALESCE(SUM(CASE WHEN accepted = 1 THEN total_amount ELSE 0 END), 0) AS revenue " +
        "FROM order_stats";

    try (Connection c = db();
         PreparedStatement ps = c.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        if (rs.next()) {
            orderCount = rs.getLong("total");
            accepted = rs.getLong("accepted");
            rejected = rs.getLong("rejected");
            revenue = rs.getBigDecimal("revenue");
        }

    } catch (SQLException e) {
        sendJson(ex, 503,
            "{\"error\":\"Không đọc được thống kê đơn hàng: " +
            escape(e.getMessage()) + "\"}");
        return;
    }

    String json =
        "{\"productCount\":" + sku +
        ",\"totalStock\":" + stock +
        ",\"lowStock\":" + lowStock +
        ",\"orderCount\":" + orderCount +
        ",\"acceptedOrders\":" + accepted +
        ",\"rejectedOrders\":" + rejected +
        ",\"revenue\":" + revenue.toPlainString() +
        ",\"products\":" + productsJson(products) +
        "}";

    sendJson(ex, 200, json);
}

    private static void handleProducts(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) { sendJson(ex,405,"{\"error\":\"Phương thức không được hỗ trợ\"}"); return; }
        List<SanPham> products=fetchProducts(); if(products==null){sendJson(ex,503,"{\"error\":\"Không kết nối được Java Server. Hãy khởi động lại Server.\"}");return;} sendJson(ex,200,productsJson(products));
    }
    private static List<SanPham> fetchProducts() {
        try(Socket socket=new Socket(TCP_HOST,TCP_PORT); ObjectOutputStream out=new ObjectOutputStream(socket.getOutputStream())) { out.flush(); try(ObjectInputStream in=new ObjectInputStream(socket.getInputStream())) { out.writeObject("DANH_SACH");out.flush();Object response=in.readObject(); if(response instanceof List<?> list){List<SanPham> result=new ArrayList<>();for(Object x:list)if(x instanceof SanPham p)result.add(p);return result;} } } catch(Exception ignored){} return null;
    }
    private static String productsJson(List<SanPham> list){StringBuilder j=new StringBuilder("[");boolean first=true;for(SanPham p:list){if(!first)j.append(',');first=false;j.append("{\"ma\":\"").append(escape(p.getMa())).append("\",\"ten\":\"").append(escape(p.getTen())).append("\",\"donGia\":").append(p.getDonGia()).append(",\"soLuongTon\":").append(p.getSoLuongTon()).append('}');}return j.append(']').toString();}
    private static void handleOrders(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) { sendJson(ex,405,"{\"error\":\"Phương thức không được hỗ trợ\"}"); return; }
        User user=auth(ex); if(user==null || !"CUSTOMER".equals(user.role())){sendJson(ex,401,"{\"error\":\"Vui lòng đăng nhập tài khoản khách hàng để đặt hàng\"}");return;}
        String body=body(ex); List<DongHang> items=new ArrayList<>(); Matcher m=Pattern.compile("\\{\\s*\"maSanPham\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"\\s*,\\s*\"soLuong\"\\s*:\\s*(\\d+)\\s*}").matcher(body);while(m.find())items.add(new DongHang(unescape(m.group(1)),Integer.parseInt(m.group(2))));
        if(items.isEmpty()){sendJson(ex,400,"{\"error\":\"Giỏ hàng đang trống\"}");return;}
        DonHang order=new DonHang(user.displayName(),items);
        List<SanPham> khoProducts = fetchProducts();

if (khoProducts == null) {
    sendJson(ex, 503, "{\"error\":\"Không lấy được dữ liệu sản phẩm từ kho\"}");
    return;
}
        try(Socket socket=new Socket(TCP_HOST,TCP_PORT);ObjectOutputStream out=new ObjectOutputStream(socket.getOutputStream())){out.flush();try(ObjectInputStream in=new ObjectInputStream(socket.getInputStream())){out.writeObject(order);out.flush();Object response=in.readObject();if (response instanceof KetQua r) {
    try {
        saveOrderStats(r, user, items, khoProducts);
    } catch (SQLException e) {
        System.err.println("Không lưu được thống kê đơn hàng: " + e.getMessage());
    }

    sendJson(ex, 200,
        "{\"chapNhan\":" + r.isChapNhan() +
        ",\"maDon\":\"" + escape(r.getMaDon()) +
        "\",\"thongBao\":\"" + escape(r.getThongBao()) +
        "\",\"tongTien\":" + r.getTongTien() + "}"
    );
} else {
    sendJson(ex, 502, "{\"error\":\"Phản hồi Server không hợp lệ\"}");
}}}
        catch(Exception e){sendJson(ex,503,"{\"error\":\"Không kết nối được Java Server\"}");}
    }
  private static void saveOrderStats(
        KetQua r, User user, List<DongHang> items,
        List<SanPham> khoProducts
) throws SQLException {

    String sqlOrder = """
        INSERT INTO order_stats
        (order_code, customer_name, accepted, total_amount, message)
        VALUES (?, ?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE
        accepted = VALUES(accepted),
        total_amount = VALUES(total_amount),
        message = VALUES(message)
        """;

    Map<String, SanPham> productMap = new HashMap<>();

for (SanPham p : khoProducts) {
    productMap.put(p.getMa(), p);
}

    String sqlDetail = """
        INSERT INTO order_details
        (order_code, product_code, product_name,
         quantity, unit_price, subtotal)
        VALUES (?, ?, ?, ?, ?, ?)
        """;

    try (Connection c = db()) {
        c.setAutoCommit(false);

        try {
            // Lưu thông tin đơn hàng
            try (PreparedStatement ps = c.prepareStatement(sqlOrder)) {
                ps.setString(1, r.getMaDon());
                ps.setString(2, user.displayName());
                ps.setBoolean(3, r.isChapNhan());
                ps.setBigDecimal(
                    4,
                    new BigDecimal(String.valueOf(r.getTongTien()))
                );
                ps.setString(5, r.getThongBao());
                ps.executeUpdate();
            }

            // Chỉ lưu chi tiết nếu đơn hàng được chấp nhận
            if (r.isChapNhan()) {

                // Xóa chi tiết cũ nếu mã đơn đã tồn tại
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM order_details WHERE order_code = ?")) {
                    ps.setString(1, r.getMaDon());
                    ps.executeUpdate();
                }
            for (DongHang dong : items) {

               SanPham product = productMap.get(dong.getMaSanPham());

if (product == null) {
    throw new SQLException(
        "Không tìm thấy sản phẩm trong kho: " + dong.getMaSanPham()
    );
}

String productName = product.getTen();
BigDecimal unitPrice = BigDecimal.valueOf(product.getDonGia());

int quantity = dong.getSoLuong();

BigDecimal subtotal = unitPrice.multiply(
    BigDecimal.valueOf(quantity)
);

// Lưu chi tiết sản phẩm vào order_details
try (PreparedStatement detailPs = c.prepareStatement(sqlDetail)) {
    detailPs.setString(1, r.getMaDon());
    detailPs.setString(2, dong.getMaSanPham());
    detailPs.setString(3, productName);
    detailPs.setInt(4, quantity);
    detailPs.setBigDecimal(5, unitPrice);
    detailPs.setBigDecimal(6, subtotal);
    detailPs.executeUpdate();
}
     }
        }
            c.commit();

        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }
}

    private static User auth(HttpExchange ex){String t=token(ex);return t==null?null:SESSIONS.get(t);}
    private static String token(HttpExchange ex){String h=ex.getRequestHeaders().getFirst("Authorization");return h!=null&&h.startsWith("Bearer ")?h.substring(7):null;}
    private static String body(HttpExchange ex)throws IOException{return new String(ex.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);}
    private static String hash(String password){
        try { byte[] salt=new byte[16]; RANDOM.nextBytes(salt); PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,120000,256); byte[] key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); spec.clearPassword(); return Base64.getEncoder().encodeToString(salt)+":"+Base64.getEncoder().encodeToString(key); }
        catch(Exception e){throw new IllegalStateException("Không thể mã hóa mật khẩu",e);}
    }
    private static boolean verifyPassword(String password,String stored){
        try { String[] parts=stored.split(":",2); if(parts.length!=2)return false; byte[] salt=Base64.getDecoder().decode(parts[0]); byte[] expected=Base64.getDecoder().decode(parts[1]); PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,120000,256); byte[] actual=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); spec.clearPassword(); return MessageDigest.isEqual(expected,actual); }
        catch(Exception e){return false;}
    }
    private static String jsonString(String json,String key){Matcher m=Pattern.compile("\""+Pattern.quote(key)+"\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json);return m.find()?unescape(m.group(1)):null;}
    private static String unescape(String s){StringBuilder r=new StringBuilder();for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='\\'&&i+1<s.length()){char n=s.charAt(++i);switch(n){case 'n'->r.append('\n');case 'r'->r.append('\r');case 't'->r.append('\t');case '"','\\','/'->r.append(n);default->r.append(n);}}else r.append(c);}return r.toString();}
    private static String escape(String s){return s==null?"":s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t");}
    private static void handleStatic(HttpExchange ex)throws IOException{if(!"GET".equalsIgnoreCase(ex.getRequestMethod())){sendText(ex,405,"Method Not Allowed","text/plain; charset=utf-8");return;}String path=ex.getRequestURI().getPath();if(path==null||path.equals("/"))path="/index.html";Path f=WEB_ROOT.resolve(path.substring(1)).normalize();if(!f.startsWith(WEB_ROOT)||!Files.isRegularFile(f)){sendText(ex,404,"Không tìm thấy trang.","text/plain; charset=utf-8");return;}String n=f.toString();String lower=n.toLowerCase(Locale.ROOT);String type=lower.endsWith(".css")?"text/css; charset=utf-8":lower.endsWith(".js")?"application/javascript; charset=utf-8":lower.endsWith(".svg")?"image/svg+xml":lower.endsWith(".png")?"image/png":(lower.endsWith(".jpg")||lower.endsWith(".jpeg"))?"image/jpeg":lower.endsWith(".webp")?"image/webp":"text/html; charset=utf-8";byte[] b=Files.readAllBytes(f);ex.getResponseHeaders().set("Content-Type",type);ex.sendResponseHeaders(200,b.length);ex.getResponseBody().write(b);ex.close();}
    private static void sendJson(HttpExchange ex,int status,String body)throws IOException{sendText(ex,status,body,"application/json; charset=utf-8");}
    private static void sendText(HttpExchange ex,int status,String body,String type)throws IOException{byte[] b=body.getBytes(StandardCharsets.UTF_8);Headers h=ex.getResponseHeaders();h.set("Content-Type",type);h.set("Cache-Control","no-store");ex.sendResponseHeaders(status,b.length);ex.getResponseBody().write(b);ex.close();}
}
