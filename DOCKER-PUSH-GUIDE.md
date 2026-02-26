# Hướng dẫn Build và Push Docker Images lên Docker Hub

## Yêu cầu
- Docker Desktop đã cài đặt và đang chạy
- Tài khoản Docker Hub (username: `binhdiamond`)

## Chạy Docker Compose (Local Testing)

### Khởi động tất cả services
```bash
docker-compose up -d
```
### Tắt và xóa containers
```bash
# Tắt services (giữ lại volumes)
docker-compose down

# Tắt và xóa volumes (xóa database)
docker-compose down -v

# Tắt và xóa images
docker-compose down --rmi all
```

## Bước 1: Đăng nhập Docker Hub

```bash
docker login
```

Nhập username và password khi được yêu cầu.

## Bước 2: Build Images

### Build Java Spring Boot App
```bash
docker build --no-cache -t binhdiamond/sentry-app:latest -f Dockerfile .
```

### Build Python Handwriting Service
```bash
docker build --no-cache -t binhdiamond/sentry-python:latest -f Dockerfile.python .
```

## Bước 3: Push Images lên Docker Hub

### Push Java App
```bash
docker push binhdiamond/sentry-app:latest
```

### Push Python Service
```bash
docker push binhdiamond/sentry-python:latest
```

## Bước 4: Verify Images

Kiểm tra images đã được push thành công:
```bash
docker images | findstr sentry
```

Hoặc truy cập: https://hub.docker.com/u/winhtuan




### Xem logs
```bash
# Xem logs tất cả services
docker-compose logs -f

# Xem logs của service cụ thể
docker-compose logs -f app
docker-compose logs -f mysql
docker-compose logs -f python-handwriting
```
