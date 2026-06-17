# Phần 1 - Phân tích logic: UserDetailsService và PasswordEncoder

## 1. Vai trò và chức năng của UserDetailsService trong Spring Security

### 1.1. Định nghĩa

`UserDetailsService` là một **interface cốt lõi** trong kiến trúc bảo mật của Spring Security, chịu trách nhiệm **tải thông tin người dùng** từ nguồn dữ liệu (database, LDAP, file,...) dựa trên `username`.

### 1.2. Vai trò trong kiến trúc xác thực

- **Cầu nối giữa Spring Security và nguồn dữ liệu**: Khi người dùng gửi yêu cầu đăng nhập, `AuthenticationManager` sẽ ủy quyền cho `AuthenticationProvider` (thường là `DaoAuthenticationProvider`). Provider này gọi phương thức `loadUserByUsername(String username)` của `UserDetailsService` để truy xuất thông tin người dùng.
- **Trả về đối tượng `UserDetails`**: Phương thức `loadUserByUsername()` trả về một đối tượng `UserDetails` chứa:
  - `username` — tên đăng nhập
  - `password` — mật khẩu đã mã hóa (hash)
  - `authorities` — danh sách quyền/vai trò (ví dụ: `ROLE_USER`, `ROLE_ADMIN`)
  - Các cờ trạng thái: `isAccountNonExpired`, `isAccountNonLocked`, `isCredentialsNonExpired`, `isEnabled`
- **Tách biệt logic xác thực và logic truy xuất dữ liệu**: Spring Security không cần biết dữ liệu người dùng được lưu ở đâu (MySQL, PostgreSQL, MongoDB,...). Nó chỉ cần một implementation của `UserDetailsService`.

### 1.3. CustomUserDetailsService

Khi xây dựng `CustomUserDetailsService`, chúng ta **implement interface `UserDetailsService`** và override phương thức `loadUserByUsername()` để:
1. Truy vấn database thông qua `UserRepository` (JPA)
2. Chuyển đổi entity `User` từ database thành đối tượng `UserDetails` mà Spring Security hiểu được
3. Ném `UsernameNotFoundException` nếu không tìm thấy người dùng

---

## 2. Vai trò và chức năng của PasswordEncoder trong Spring Security

### 2.1. Định nghĩa

`PasswordEncoder` là một **interface** trong Spring Security cung cấp cơ chế **mã hóa (encode)** và **xác minh (matches)** mật khẩu.

### 2.2. Vai trò trong kiến trúc xác thực

- **Mã hóa mật khẩu khi đăng ký**: Khi người dùng tạo tài khoản mới, `PasswordEncoder.encode(rawPassword)` được gọi để chuyển mật khẩu thuần (plain text) thành chuỗi hash trước khi lưu vào database.
- **Xác minh mật khẩu khi đăng nhập**: `DaoAuthenticationProvider` sử dụng `PasswordEncoder.matches(rawPassword, encodedPassword)` để so sánh mật khẩu người dùng nhập vào với mật khẩu hash đã lưu trong database.
- **Đảm bảo tính bảo mật**: Mật khẩu không bao giờ được lưu hoặc truyền dưới dạng văn bản thuần túy.

### 2.3. Các phương thức chính

| Phương thức | Mô tả |
|---|---|
| `encode(CharSequence rawPassword)` | Mã hóa mật khẩu thô thành chuỗi hash |
| `matches(CharSequence rawPassword, String encodedPassword)` | So sánh mật khẩu thô với mật khẩu đã mã hóa |

---

## 3. Tại sao lưu trữ mật khẩu Plain Text hoặc sử dụng NoOpPasswordEncoder là cực kỳ nguy hiểm?

### 3.1. Rủi ro của Plain Text Password

Ngay cả khi database được bảo vệ bằng firewall, VPN, và các biện pháp an ninh mạng mạnh mẽ, việc lưu mật khẩu dạng plain text vẫn **cực kỳ nguy hiểm** vì:

| Rủi ro | Giải thích |
|---|---|
| **SQL Injection** | Kẻ tấn công có thể khai thác lỗ hổng SQL Injection để truy xuất toàn bộ bảng `users`, bao gồm mật khẩu dạng rõ ràng. |
| **Insider Threat (Mối đe dọa nội bộ)** | DBA, developer, hoặc bất kỳ ai có quyền truy cập database đều có thể đọc được mật khẩu của tất cả người dùng. |
| **Data Breach (Rò rỉ dữ liệu)** | Khi database bị đánh cắp (qua backup, log, hoặc tấn công), toàn bộ mật khẩu lập tức bị lộ mà không cần giải mã. |
| **Password Reuse Attack** | Phần lớn người dùng sử dụng cùng một mật khẩu cho nhiều dịch vụ. Lộ mật khẩu ở một hệ thống → tất cả hệ thống khác cũng bị ảnh hưởng. |
| **Vi phạm quy định** | Các tiêu chuẩn bảo mật như GDPR, PCI-DSS, HIPAA đều **yêu cầu bắt buộc** mã hóa mật khẩu. Vi phạm có thể bị phạt hàng triệu đô la. |

### 3.2. NoOpPasswordEncoder — "Encoder" không mã hóa

`NoOpPasswordEncoder` thực chất **không thực hiện bất kỳ phép mã hóa nào**. Nó chỉ đơn giản trả về mật khẩu nguyên bản:

```java
// NoOpPasswordEncoder.encode("myPassword") → "myPassword"
// NoOpPasswordEncoder.matches("myPassword", "myPassword") → true
```

Điều này tương đương với việc lưu plain text, mang lại **tất cả các rủi ro** đã nêu ở trên. Spring Security đã đánh dấu `NoOpPasswordEncoder` là **@Deprecated** và chỉ nên dùng cho mục đích testing/demo.

### 3.3. Các phương pháp hash yếu (MD5, SHA-1)

Ngay cả các thuật toán hash cũ như MD5 hoặc SHA-1 cũng không an toàn vì:
- **Tốc độ quá nhanh**: GPU hiện đại có thể tính hàng tỷ MD5 hash/giây → dễ dàng brute-force
- **Rainbow Table**: Bảng tra cứu hash được tính sẵn cho hàng triệu mật khẩu phổ biến
- **Không có Salt**: Hai người dùng có cùng mật khẩu sẽ có cùng hash → dễ phát hiện mẫu

---

## 4. Tại sao BCryptPasswordEncoder được khuyến nghị sử dụng?

### 4.1. Đặc điểm của BCrypt

BCrypt là thuật toán hash mật khẩu được thiết kế đặc biệt cho mục đích bảo mật, với các ưu điểm vượt trội:

| Đặc điểm | Mô tả |
|---|---|
| **Adaptive Cost Factor (Hệ số chi phí thích ứng)** | BCrypt cho phép cấu hình "strength" (mặc định = 10). Mỗi khi tăng 1 đơn vị, thời gian hash **tăng gấp đôi**. Điều này giúp BCrypt luôn theo kịp sức mạnh phần cứng — khi CPU/GPU mạnh hơn, ta chỉ cần tăng strength. |
| **Built-in Salt (Salt tích hợp)** | BCrypt **tự động sinh một salt ngẫu nhiên** (22 ký tự) cho mỗi lần hash. Điều này đảm bảo: cùng một mật khẩu, mỗi lần hash cho kết quả **hoàn toàn khác nhau**. Rainbow table trở nên vô dụng. |
| **Chống Brute-force** | Do tốc độ hash chậm có chủ đích (khoảng 100ms–1s tùy strength), kẻ tấn công cần **hàng nghìn năm** để thử hết tất cả tổ hợp mật khẩu. |
| **Được chứng minh an toàn** | BCrypt dựa trên thuật toán mã hóa Blowfish, đã được nghiên cứu và chứng minh an toàn từ năm 1999, trải qua hơn 25 năm kiểm nghiệm thực tế. |

### 4.2. Ví dụ minh họa

```
Input:  "password123"
Output: "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"
         │  │  │                                                      │
         │  │  └── Salt (22 ký tự)                                    │
         │  └── Cost factor (10)                                      │
         └── Thuật toán (2a = BCrypt)                                 │
                                                  Hash kết quả (31 ký tự)
```

Mỗi lần hash cùng mật khẩu `"password123"`, BCrypt sinh salt mới → kết quả hash hoàn toàn khác:
```
Lần 1: "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"
Lần 2: "$2a$10$WApznUPhDubN0oeveSXHp.xUiJPHMCJBbKSA6lfKJo3P1NfG6PKZK"
```

### 4.3. So sánh các phương pháp mã hóa

| Tiêu chí | Plain Text | MD5/SHA-1 | BCrypt |
|---|---|---|---|
| Mã hóa | ❌ Không | ✅ Có | ✅ Có |
| Salt | ❌ Không | ❌ Thường không | ✅ Tự động |
| Chống Brute-force | ❌ Không | ❌ Rất yếu | ✅ Rất mạnh |
| Adaptive Cost | ❌ Không | ❌ Không | ✅ Có |
| Rainbow Table Resistant | ❌ Không | ❌ Không | ✅ Có |
| Khuyến nghị cho Production | ❌ | ❌ | ✅ |

---

## 5. Kết luận

`UserDetailsService` và `PasswordEncoder` là **hai trụ cột** trong kiến trúc xác thực của Spring Security:

- **`UserDetailsService`** đảm bảo thông tin người dùng được truy xuất linh hoạt từ bất kỳ nguồn dữ liệu nào, thay vì hard-code trong bộ nhớ.
- **`PasswordEncoder` (BCrypt)** đảm bảo mật khẩu được bảo vệ bằng thuật toán hash an toàn, chống lại các cuộc tấn công brute-force, rainbow table, và insider threat.

Kết hợp cả hai thành phần này, hệ thống EduLibrary sẽ có một cơ chế xác thực **linh hoạt, mở rộng được, và bảo mật cao** — đáp ứng các tiêu chuẩn bảo mật hiện đại.

---

## Phần 2 - Sơ đồ luồng xác thực Spring Security

### Sơ đồ luồng xác thực với CustomUserDetailsService và PasswordEncoder

```mermaid
graph TD
    A["Client gửi POST /login<br/>(username + password)"] --> B["AuthenticationFilter<br/>(UsernamePasswordAuthenticationFilter)"]
    B --> C["AuthenticationManager<br/>(ProviderManager)"]
    C --> D["AuthenticationProvider<br/>(DaoAuthenticationProvider)"]
    D --> E["CustomUserDetailsService<br/>.loadUserByUsername(username)"]
    E --> F["UserRepository<br/>.findByUsername(username)"]
    F --> G["Database<br/>(Bảng users)"]
    G -->|"Trả về Entity User"| F
    F -->|"Trả về Optional User"| E
    E -->|"Chuyển đổi thành UserDetails<br/>(username, encodedPassword, authorities)"| D
    D --> H["BCryptPasswordEncoder<br/>.matches(rawPassword, encodedPassword)"]
    H -->|"✅ Khớp"| I["Authentication thành công<br/>Tạo SecurityContext"]
    H -->|"❌ Không khớp"| J["Ném BadCredentialsException<br/>Trả về 401 Unauthorized"]
    I --> K["SecurityContextHolder<br/>lưu Authentication object"]
    K --> L["Cho phép truy cập tài nguyên<br/>dựa trên ROLE"]
    E -->|"Không tìm thấy user"| M["Ném UsernameNotFoundException"]
    M --> J
```

### Giải thích các thành phần chính

| Thành phần | Vai trò |
|---|---|
| **UsernamePasswordAuthenticationFilter** | Chặn request POST `/login`, trích xuất `username` và `password` từ request body, tạo `UsernamePasswordAuthenticationToken` |
| **AuthenticationManager (ProviderManager)** | Quản lý danh sách `AuthenticationProvider`, ủy quyền xác thực cho provider phù hợp |
| **DaoAuthenticationProvider** | Provider mặc định, sử dụng `UserDetailsService` để tải user và `PasswordEncoder` để xác minh mật khẩu |
| **CustomUserDetailsService** | Implementation tùy chỉnh của `UserDetailsService`, truy vấn database qua JPA Repository |
| **UserRepository** | JPA Repository kế thừa `JpaRepository`, cung cấp phương thức `findByUsername()` |
| **BCryptPasswordEncoder** | Xác minh mật khẩu người dùng nhập vào có khớp với hash BCrypt trong database hay không |
| **SecurityContextHolder** | Lưu trữ `Authentication` object sau khi xác thực thành công, cho phép truy cập thông tin user trong toàn bộ request lifecycle |

### Sơ đồ kiến trúc tổng thể các class

```mermaid
classDiagram
    class UserDetailsService {
        <<interface>>
        +loadUserByUsername(username: String) UserDetails
    }

    class CustomUserDetailsService {
        -userRepository: UserRepository
        +loadUserByUsername(username: String) UserDetails
    }

    class UserRepository {
        <<interface>>
        +findByUsername(username: String) Optional~User~
    }

    class User {
        -id: Long
        -username: String
        -password: String
        -roles: String
    }

    class SecurityConfig {
        +passwordEncoder() BCryptPasswordEncoder
        +securityFilterChain(http: HttpSecurity) SecurityFilterChain
    }

    class PasswordEncoder {
        <<interface>>
        +encode(rawPassword: CharSequence) String
        +matches(rawPassword: CharSequence, encodedPassword: String) boolean
    }

    class BCryptPasswordEncoder {
        +encode(rawPassword: CharSequence) String
        +matches(rawPassword: CharSequence, encodedPassword: String) boolean
    }

    UserDetailsService <|.. CustomUserDetailsService : implements
    CustomUserDetailsService --> UserRepository : uses
    UserRepository --> User : queries
    PasswordEncoder <|.. BCryptPasswordEncoder : implements
    SecurityConfig --> BCryptPasswordEncoder : creates Bean
    SecurityConfig --> CustomUserDetailsService : auto-wired
```
