# Nova Store - Java Client/Server + MySQL

## Tinh nang
- 20 san pham cong nghe, ma SP01-SP20; du lieu kho duoc quan ly boi Java TCP Server va luu vao `data/khohang.dat`.
- Website doc danh sach san pham qua HTTP gateway (8081), gateway giao tiep TCP Server (5000).
- Dang ky, dang nhap bang ten dang nhap/email/so dien thoai, dang xuat; role CUSTOMER va ADMIN.
- Mat khau duoc bam PBKDF2-HMAC-SHA256 co salt, khong luu mat khau thuan.
- Admin demo: `admin` / `Admin@123` (doi mat khau khi trien khai that).
- Anh san pham la anh chup san pham tu cac trang nha ban/thuong hieu, moi ma san pham co mot URL anh rieng; website can Internet de tai anh. CSS dung `object-fit: contain` de khong cat mat san pham.

## 1. Yeu cau
- JDK 17 tro len.
- XAMPP MySQL/MariaDB dang chay tren cong 3306.
- MySQL Connector/J 9.5.0: file `mysql-connector-j-9.5.0.jar` dat trong `lib/`.

Neu mày da tai JAR vao Downloads, chay PowerShell o thu muc project:
```powershell
New-Item -ItemType Directory -Force .\lib
Copy-Item "$env:USERPROFILE\Downloads\mysql-connector-j-9.5.0.jar" ".\lib\mysql-connector-j-9.5.0.jar"
```
Neu file co hau to `(1)`, doi ten no thanh `mysql-connector-j-9.5.0.jar` truoc khi copy.

## 2. Tao database
1. Mo `http://localhost/phpmyadmin`.
2. Chon tab **Nhap (Import)**.
3. Chon `sql/novastore.sql`, bam **Thuc hien**.
4. Database `novastore` va bang `users` se duoc tao.

Cau hinh mac dinh XAMPP: host `localhost`, port `3306`, database `novastore`, user `root`, password rong. Neu may co mat khau:
```powershell
$env:DB_USER="root"
$env:DB_PASSWORD="mat_khau_mysql"
```
Neu port khac 3306, dat `DB_URL` tuong ung:
```powershell
$env:DB_URL="jdbc:mysql://localhost:3307/novastore?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh"
```

## 3. Bien dich (PowerShell trong thu muc goc DeTai32_MySQL)
```powershell
New-Item -ItemType Directory -Force out
$files = Get-ChildItem -Path .\src -Recurse -File -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp ".\lib\mysql-connector-j-9.5.0.jar" -d out $files
```

## 4. Chay
```powershell
java -cp "out;lib/mysql-connector-j-9.5.0.jar" server.Server
```
Mo `http://localhost:8081`. Khong dong Terminal dang chay server. Khi sua code, dung server bang Ctrl+C, bien dich lai roi chay lai.

## 5. Quan trong
- Neu thay `No suitable driver found`, JAR chua nam trong `lib` hoac classpath chua dung.
- Neu thay `Unknown database novastore`, import file SQL.
- Neu thay `Access denied`, kiem tra DB_USER/DB_PASSWORD.
- Danh sach va ton kho san pham duoc luu trong file `data/khohang.dat` de phuc vu bai Java Client-Server truyen doi tuong; tai khoan va dang nhap luu trong MySQL `novastore.users`.
- Khi mo project lan dau, server tu them san pham con thieu. Du lieu ton kho cu cua cac ma san pham da ton tai duoc giu nguyen.
- Cac anh san pham duoc tai tu URL ngoai, can Internet; neu mot nha ban doi URL, anh do co the khong tai duoc. Cac link anh duoc liet ke trong `IMAGE_SOURCES.md`.

## 6. Kiem tra sau khi chay
- Terminal phai hien `Da ket noi MySQL: novastore / users`.
- Terminal phai hien `Giao dien web: http://localhost:8081` va `Server ban hang dang chay tai cong 5000`.
- Website hien 20 ma SP01-SP20.
- Thu dang ky mot tai khoan CUSTOMER, dang xuat, dang nhap lai.
- Dang nhap admin bang tai khoan demo de xem bang dieu khien.

## Chay nhanh tren Windows
Mo PowerShell tai thu muc `DeTai32_MySQL`, sau do chay:
```powershell
.\run.ps1
```
Script tu tim JAR trong Downloads, copy vao `lib`, bien dich va khoi dong Server. Neu Windows chan script, chay `Set-ExecutionPolicy -Scope Process Bypass` trong cua so PowerShell hien tai roi chay lai ` .\run.ps1`.

## Báo cáo đồ án

- Báo cáo LaTeX (Overleaf): [Xem báo cáo Nova Store](https://www.overleaf.com/project/6b145d56b0e7561057e7da87)
