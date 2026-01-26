## VMALL
VMALL là một **dự án backend thương mại điện tử** được xây dựng theo kiến trúc **microservices** bằng **Java & Spring Boot**. Dự án tập trung vào việc thiết kế hệ thống backend có khả năng mở rộng, tách biệt các service và áp dụng các công nghệ phổ biến trong môi trường thực tế.
---
## Mục tiêu dự án

* Xây dựng một hệ thống **backend hoàn chỉnh** theo kiến trúc microservices
* Thực hành thiết kế **RESTful API** theo chuẩn và có tài liệu rõ ràng
* Áp dụng **RabbitMQ** cho xử lý bất đồng bộ giữa các service
* Tích hợp **Email service** phục vụ thông báo hệ thống
* Hoàn thiện một dự án **portfolio backend** có khả năng mở rộng và triển khai thực tế
---
## Kiến trúc tổng quan

Hệ thống được thiết kế theo mô hình **microservices**, mỗi service đảm nhiệm một chức năng riêng và giao tiếp với nhau thông qua Feign Client và message queue.

Các thành phần chính bao gồm:

* **API Gateway**: Điểm vào duy nhất của hệ thống, điều hướng request đến các service tương ứng
* **Config Server**: Quản lý cấu hình tập trung cho toàn bộ hệ thống
* **Discovery Service**: Đăng ký và phát hiện các service
* **Business Services**: Các service xử lý nghiệp vụ chính của hệ thống (user, mall, shipment, notification)
* **Message Queue (RabbitMQ): Xử lý các tác vụ bất đồng bộ và giao tiếp giữa các service
---
## Các service chính:

* **api-gateway**: Định tuyến request và kiểm soát truy cập
* **config-server**: Quản lý cấu hình tập trung
* **discovery-service**: Service registry
* **user-manager**: Quản lý người dùng
* **mall-service**: Xử lý nghiệp vụ cốt lõi (sản phẩm, đơn hàng)
* **shipment-service**: Xử lý vận chuyển
* **notification-service**: Gửi thông báo và email
* **common-lib**: Thư viện dùng chung cho các service
---
## Vai trò trong dự án:

* Phát triển **toàn bộ backend** cho dự án
* Thiết kế và triển khai kiến trúc **microservices**
* Xây dựng các **RESTful API** cho từng service
* Tích hợp **RabbitMQ** cho xử lý bất đồng bộ
* Tích hợp **Spring Boot Starter Mail** để gửi email thông báo
* Tài liệu hóa và kiểm thử API bằng **Swagger UI**
* Docker hóa hệ thống phục vụ phát triển và triển khai
---
## Công nghệ sử dụng:

* **Java, Spring Boot**
* **Spring Cloud (API Gateway, Config Server, Discovery Service)**
* **RabbitMQ**
* **Swagger UI**
* **Spring Boot Starter Mail**
* **Docker, Docker Compose**
* **RESTful API, JSON**
---
## Các phần mềm cần có: MySQL Workbench, Docker Desktop
## Hướng dẫn chạy dự án:
# Clone project
git clone https://github.com/hieuhoadang/vmall.git

# Di chuyển vào thư mục dự án
cd vmall

# Khởi chạy hệ thống bằng Docker Compose
docker-compose up -d --build

# Sau khi khởi động:
* Các service sẽ tự đăng ký với **Discovery Service**
* API được truy cập thông qua **API Gateway**
* Swagger UI có sẵn trên từng service để test API (**trừ notification-service**)
---
- Thứ tự chạy các service: discovery-service -> config-server -> user-manager -> mall-service -> shipment-service -> notification-service -> api-gateway ( chạy cuối khi các service kia đã chạy )
- Để vào url, ta truy cập: http://localhost:8888/<tên service>/swagger-ui/index.html
    VD: http://localhost:8888/user-manager/swagger-ui/index.html
- Nếu trùng cổng trong MySQL, vào Services tìm MYSQL80 và tạm thời tắt đi để tránh lỗi.
- Chuẩn bị một tài khoản đăng ký để nhận email thật, video hướng dẫn đăng ký: https://www.youtube.com/watch?v=3_ma4FFiDng
- Lệnh chèn 1 bản ghi vào cơ sở dữ liệu:
  use notification_db;
  insert into email_accounts(username, app_password, is_active, created_at, updated_at) value ('<địa chỉ_email>','<mật khẩu ứng dụng>',1,now(), now());
##  Ghi chú
* Dự án tập trung vào **backend**, không bao gồm frontend
* Hệ thống đang trong quá trình hoàn thiện và mở rộng trong tương lai
