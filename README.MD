# EP11 String Protection (`ep11xxx`)

## 1. Tổng quan dự án

**EP11 String Protection (`ep11xxx`)** là hệ thống plugin Gradle và thư viện giải mã thời gian chạy (runtime) dùng để mã hóa tự động toàn bộ chuỗi ký tự (string literals) trong mã nguồn Java và Kotlin ngay ở bước biên dịch (build-time).

Thay vì để lộ các chuỗi nhạy cảm (URL API, endpoint, khóa bí mật, tên thư viện native, hằng số cấu hình) dưới dạng văn bản thuần túy trong file DEX hoặc AAR/JAR, plugin can thiệp trực tiếp ở tầng bytecode ASM để thay thế chuỗi gốc bằng dữ liệu đã mã hóa đi kèm lệnh gọi giải mã động lúc ứng dụng khởi chạy.

### Mục tiêu thiết kế

* **Hiệu năng giải mã cao:** Sử dụng thuật toán mã hóa luồng ARX kết hợp Xoroshiro128+ thuần phép toán bit trên thanh ghi `long`, nhanh hơn đáng kể so với AES/JCA truyền thống và không cấp phát bộ nhớ dư thừa.
* **Chống phân tích tĩnh và công cụ dịch ngược tự động:** Nén dữ liệu mã hóa thành mảng `long[]`, truyền khóa 64-bit ngẫu nhiên từng chuỗi qua thanh ghi thay vì `const-string`, và phân tán điểm gọi qua nhiều phương thức nạp chồng.
* **Không phụ thuộc thư viện ngoài:** Module `RunTime` viết 100% bằng Java thuần túy (không kéo theo `kotlin-stdlib`), kích thước siêu nhẹ, không xâm lấn mã nguồn nghiệp vụ.
* **Tự động hóa theo biến thể build:** Chỉ kích hoạt trên biến thể `release`, giữ nguyên bản `debug` để thuận tiện gỡ lỗi.

---

## 2. Tính năng cốt lõi

| Tính năng | Mô tả chi tiết |
| --- | --- |
| **Hỗ trợ Java & Kotlin** | Xử lý trực tiếp ở tầng ASM bytecode nên hoạt động đồng nhất cho cả Java và Kotlin trên APK lẫn AAR/JAR. |
| **Thuật toán lai ARX + Xoroshiro128+** | Khởi tạo trạng thái 128-bit từ khóa qua hàm trộn SplitMix64, sinh luồng khóa động kèm **Nonce ngẫu nhiên 32-bit** và **phản hồi bản mã (Ciphertext Feedback)** — cùng một chuỗi gốc khi mã hóa nhiều lần cho ra các mảng dữ liệu hoàn toàn khác nhau. |
| **Chế độ nén `packedMode` (`long[]`)** | Đóng gói độ dài và dữ liệu mã hóa vào mảng `long[]`, giảm gần 8 lần số lệnh khởi tạo bytecode trong DEX và xóa bỏ đặc trưng `new byte[]` / `fill-array-data`. |
| **Khóa 64-bit từng chuỗi (`perStringSeed`)** | Sinh hạt giống `long` ngẫu nhiên riêng cho từng chuỗi (trộn với `buildSalt` của mỗi lần build) và truyền trực tiếp qua thanh ghi nguyên thủy (`J`), loại bỏ hoàn toàn chuỗi khóa `const-string` trong DEX. |
| **Đa hình điểm gọi (`polymorphicDispatch`)** | Phân phối ngẫu nhiên các lệnh giải mã tới 6 cổng phương thức nạp chồng trong `Runtime` (`decrypt`, `decode`, `resolve`, `read`, `fetch`, `get`) thay vì gom về một hàm duy nhất. |
| **Bao phủ toàn diện 3 nguồn chuỗi** | Mã hóa đồng thời: (1) hằng chuỗi `LDC` trong thân hàm, (2) chuỗi ghép động `invokedynamic` (`makeConcatWithConstants` trên Java 9+/Kotlin), và (3) hằng số tĩnh `static final String` / `const val` (gỡ thuộc tính `ConstantValue` và chèn lệnh khởi tạo vào `<clinit>`). |
| **Đa dạng chế độ truyền tải** | Hỗ trợ 3 định dạng dữ liệu: `packedMode` (`long[]` — mặc định), `bytesMode` (`byte[]` thô), và chế độ văn bản Base64 (`String`). |
| **Lọc gói & Audit Mapping** | Hỗ trợ whitelist (`fogPackages`), blacklist (`excludePackages`), ngưỡng độ dài tối thiểu (`minLength`), công tắc tắt nhanh qua CLI và xuất file đối chiếu `plaintext -> ciphertext`. |

---

## 3. Hướng dẫn tích hợp nhanh

### Bước 1: Khai báo plugin và thư viện

Trong `build.gradle.kts` gốc của dự án (hoặc qua `buildSrc` / composite build):

```kotlin
buildscript {
    dependencies {
        classpath("com.ep11.xxx:BuildTime:1.0.0")
    }
}

```

Trong `app/build.gradle.kts` (hoặc module library):

```kotlin
plugins {
    id("com.android.application")
    id("com.ep11.xxx")
}

dependencies {
    implementation("com.ep11.xxx:RunTime:1.0.0")
}

```

### Bước 2: Cấu hình DSL `ep11xxx` (tùy chọn)

Nếu bỏ qua khối cấu hình này, plugin sẽ tự động chạy với bộ thông số bảo vệ tối ưu mặc định (`algorithm = "ep11"`, `packedMode = true`, `perStringSeed = true`, `polymorphicDispatch = true`).

```kotlin
ep11xxx {
    enabled.set(true)
    algorithm.set("ep11")
    // key.set("khoa-bi-mat-cua-ban")       // Tùy chọn: ghi đè khóa gốc mặc định
    minLength.set(1)
    packedMode.set(true)                     // Nén thành mảng long[] (mặc định: true)
    bytesMode.set(true)                      // Dùng byte[] thô nếu tắt packedMode (mặc định: true)
    perStringSeed.set(true)                  // Khóa long 64-bit ngẫu nhiên từng chuỗi (mặc định: true)
    polymorphicDispatch.set(true)            // Gọi đa hình qua 6 hàm Runtime (mặc định: true)
    // randomKeyPerString.set(false)         // Khóa chuỗi ngẫu nhiên (chỉ dùng khi tắt perStringSeed)
    // randomKeyLength.set(16)
    // mappingEnabled.set(true)              // Xuất file mapping tại build/outputs/ep11xxx/
    // fogPackages.add("com.your.app")       // Chỉ mã hóa các package này (rỗng = toàn bộ project)
    // excludePackages.add("com.your.app.model") // Loại trừ các package này (ưu tiên cao hơn)
}

```

### Bước 3: Biên dịch bản Release

```bash
./gradlew assembleRelease

```

* Bản `release` sẽ được mã hóa tự động; bản `debug` được bỏ qua hoàn toàn.
* Tắt nhanh qua dòng lệnh mà không cần sửa file Gradle:
```bash
./gradlew assembleRelease -Pep11.xxx.enabled=false

```



---

## 4. Tham chiếu cấu hình DSL

Cấu hình được định nghĩa qua `com.ep11.xxx.plugin.Extension` (`ep11xxx { }`):

| Thuộc tính | Kiểu dữ liệu | Mặc định | Ý nghĩa |
| --- | --- | --- | --- |
| `enabled` | `Boolean` | `true` | Bật/tắt plugin. Có thể ghi đè bằng `-Pep11.xxx.enabled=false`. |
| `algorithm` | `String` | `"ep11"` | ID thuật toán (`"ep11"` hoặc tên đầy đủ của class tự định nghĩa cài đặt `com.ep11.xxx.Byte`). |
| `key` | `String` | Mặc định nội bộ | Khóa gốc dùng để dẫn xuất luồng khóa. Nếu không đặt, hệ thống dùng `DEFAULT_KEY`. |
| `packedMode` | `Boolean` | `true` | Đóng gói dữ liệu mã hóa thành mảng `long[]`. |
| `bytesMode` | `Boolean` | `true` | Xuất dữ liệu dưới dạng `byte[]` thô (áp dụng khi `packedMode = false`). Nếu cả hai đều `false` sẽ dùng Base64 `String`. |
| `perStringSeed` | `Boolean` | `true` | Sinh khóa `long` 64-bit độc lập cho từng chuỗi và truyền qua thanh ghi. |
| `polymorphicDispatch` | `Boolean` | `true` | Chọn ngẫu nhiên 1 trong 6 hàm giải mã (`decrypt`, `decode`, `resolve`, `read`, `fetch`, `get`). |
| `buildSalt` | `Long` | Ngẫu nhiên mỗi lần build | Giá trị muối 64-bit trộn vào `seed` của từng chuỗi để mỗi bản build sinh ra bộ khóa khác nhau. |
| `randomKeyPerString` | `Boolean` | `false` | Sinh khóa dạng chuỗi (`String`) ngẫu nhiên cho từng chuỗi (chỉ có tác dụng khi `perStringSeed = false`). |
| `randomKeyLength` | `Int` | `16` | Độ dài khóa chuỗi ngẫu nhiên (tính bằng ký tự). |
| `fogPackages` | `List<String>` | `[]` | Danh sách tiền tố package được phép mã hóa (để trống = mã hóa toàn bộ module). |
| `excludePackages` | `List<String>` | `[]` | Danh sách tiền tố package loại trừ (độ ưu tiên cao hơn `fogPackages`). |
| `minLength` | `Int` | `1` | Độ dài tối thiểu của chuỗi để áp dụng mã hóa; chuỗi ngắn hơn được giữ nguyên. |
| `mappingEnabled` | `Boolean` | `false` | Xuất file đối chiếu ra `build/outputs/ep11xxx/mapping-<variant>.txt`. |

---

## 5. Cấu trúc dự án & Cơ chế hoạt động từng file

Dự án được chia thành 2 module độc lập nhằm tách biệt hoàn toàn giữa công cụ biên dịch (chỉ chạy trên máy build) và thư viện giải mã (đóng gói vào APK/AAR):

```text
EP11StringProtection/
├── RunTime/                                      # Thư viện giải mã Java thuần túy (0 dependency)
│   └── src/main/java/com/ep11/xxx/
│       ├── Byte.java                             # Hợp đồng (interface) mã hóa/giải mã chung
│       ├── Encryption.java                       # Thuật toán lõi ARX + Xoroshiro128+ + Nonce
│       ├── Generator.java                        # Interface sinh khóa động
│       ├── Random.java                           # Bộ sinh khóa ngẫu nhiên an toàn đa luồng
│       └── Runtime.java                          # Bộ điều phối giải mã thời gian chạy (đa hình & nạp chồng)
│
└── BuildTime/                                    # Gradle Plugin & bộ biến đổi bytecode ASM (Kotlin)
    └── src/main/kotlin/com/ep11/xxx/plugin/
        ├── BuildTime.kt                          # Điểm vào Gradle Plugin, đăng ký biến thể release
        ├── Extension.kt                          # Định nghĩa khối cấu hình DSL ep11xxx { }
        ├── Params.kt                             # Tham số @Input phục vụ Incremental Build & Cache
        ├── Factory.kt                            # AsmClassVisitorFactory kết nối AGP với lõi ASM
        └── core/                                 # Lõi xử lý bytecode ASM độc lập với AGP
            ├── PackageFilter.kt                  # Bộ lọc class theo whitelist/blacklist và chống đệ quy
            ├── Config.kt                         # Mô hình dữ liệu cấu hình bất biến (FogConfig)
            ├── ConfigResolver.kt                 # Bộ phân giải cấu hình DSL thành chiến lược mã hóa
            ├── InsnEmitter.kt                    # Bộ phát sinh lệnh bytecode (long[]/byte[]/Base64 + seed)
            ├── CoreClassVisitor.kt               # Quét class, xử lý trường hằng số ConstantValue & <clinit>
            ├── MethodVisitor.kt                  # Quét phương thức, mã hóa LDC & khử đường invokedynamic
            └── MappingWriter.kt                  # Trình ghi log đối chiếu an toàn đa tiến trình

```

### Chi tiết hoạt động module `RunTime` (`com.ep11.xxx`)

1. **`Byte.java`**
* Định nghĩa giao diện chuẩn gồm `encrypt(byte[] data, byte[] key)`, `decrypt(byte[] data, byte[] key)` và phương thức mặc định `shouldFog(String value)` để bỏ qua chuỗi rỗng. Được dùng chung bởi cả `BuildTime` lúc đóng gói và `RunTime` lúc chạy ứng dụng.


2. **`Encryption.java`**
* Cài đặt thuật toán mã hóa lõi:
* **Khởi tạo trạng thái (`initState`):** Dồn từng byte của khóa vào hai thanh ghi 64-bit (`h1`, `h2`) bằng các phép xoay bit, dịch bit và nhân hằng số nguyên tố lẻ, sau đó trộn với 4 byte `nonce` ngẫu nhiên qua hàm băm `mix64` (SplitMix64) để tạo cặp hạt giống `(s0, s1)`.
* **Vòng lặp mã hóa/giải mã:** Mỗi byte được biến đổi qua 3 bước liên tiếp: XOR với mặt nạ động trích xuất từ `s0 + s1`, xoay vòng bit trái/phải theo 3 bit thấp của luồng khóa, và cộng/trừ modulo 256 với byte cao của luồng khóa. Sau mỗi byte, giá trị bản mã được phản hồi ngược vào `s0` để tạo tính phụ thuộc chuỗi.




3. **`Generator.java` & `Random.java**`
* `Generator` khai báo hợp đồng `generateKey(String value)`. `Random` cài đặt hợp đồng này bằng `java.security.SecureRandom` để tạo chuỗi khóa ngẫu nhiên từ bảng 62 ký tự `[A-Za-z0-9]` khi bật chế độ `randomKeyPerString`.


4. **`Runtime.java`**
* Đóng vai trò trạm giải mã trung tâm trong ứng dụng:
* Chứa bảng đăng ký thuật toán `REGISTRY` (`ConcurrentHashMap`) mặc định ánh xạ `"ep11"` tới `Encryption`.
* Cung cấp hàm `unpackFromLongs(long[])` để giải nén mảng `long[]` về mảng `byte[]` gốc theo thứ tự Little-Endian và `deriveSeedKey(byte[], long)` để tái tạo khóa 128-bit từ `seed` 64-bit khớp tuyệt đối với lúc build.
* Mở 6 nhóm phương thức tĩnh (`decrypt`, `decode`, `resolve`, `read`, `fetch`, `get`), mỗi nhóm gồm 12 hàm nạp chồng (overloads) phủ đủ 3 kiểu dữ liệu đầu vào (`long[]`, `byte[]`, `String`) × 4 tổ hợp tham số khóa.





### Chi tiết hoạt động module `BuildTime` (`com.ep11.xxx.plugin`)

1. **`BuildTime.kt`**
* Cài đặt `Plugin<Project>` cho cả `com.android.application` và `com.android.library`.
* Khởi tạo `Extension` với các giá trị mặc định, kiểm tra cờ `-Pep11.xxx.enabled`, xác thực tính hợp lệ của cấu hình (`validateConfig`), và đăng ký `Factory` vào biến thể `release` thông qua API `onVariants` với phạm vi `InstrumentationScope.PROJECT` cùng chế độ tính lại frame `COMPUTE_FRAMES_FOR_INSTRUMENTED_CLASSES`.


2. **`Extension.kt` & `Params.kt**`
* `Extension` định nghĩa các thuộc tính Gradle `Property` / `ListProperty` cho người dùng khai báo trong `build.gradle.kts`.
* `Params` kế thừa `InstrumentationParameters`, gắn annotation `@Input` / `@Optional` cho toàn bộ cấu hình để Gradle theo dõi thay đổi phục vụ **Incremental Build** và **Configuration Cache**.


3. **`Factory.kt`**
* Kế thừa `AsmClassVisitorFactory<Params>`. AGP gọi `isInstrumentable()` để lọc class thông qua `PackageFilter`, sau đó gọi `createClassVisitor()` để bọc `CoreClassVisitor`.
* Lưu trữ kết quả phân giải `FogConfig` và `MappingWriter` trong bộ nhớ đệm tĩnh `ConcurrentHashMap` (`CONFIG_CACHE`, `MAPPING_WRITERS`) để tái sử dụng xuyên suốt hàng nghìn class mà không làm ảnh hưởng quá trình tuần tự hóa worker của AGP.


4. **`PackageFilter.kt`**
* Thực hiện lọc class theo thứ tự ưu tiên: (1) Luôn loại trừ 5 class của `com.ep11.xxx` để ngăn lỗi tự mã hóa chính bộ giải mã gây đệ quy vô hạn; (2) Loại trừ các class khớp `excludePackages`; (3) Nếu `fogPackages` khác rỗng, chỉ giữ lại các class khớp tiền tố trong danh sách này.


5. **`Config.kt` & `ConfigResolver.kt**`
* `FogConfig` là data class bất biến lưu trữ toàn bộ chiến lược mã hóa đã chốt.
* `FogConfigResolver.resolve()` chuẩn hóa đầu vào từ DSL, nạp thuật toán tùy chỉnh qua reflection nếu người dùng khai báo tên class riêng, tính toán giới hạn kích thước chuỗi an toàn (`32000` byte cho `packedMode`, `8000` byte cho `bytesMode`, `45000` byte cho Base64) và khóa gốc tương ứng.


6. **`InsnEmitter.kt`**
* Bộ phát sinh lệnh ASM dùng chung cho toàn bộ các điểm mã hóa:
* Tính toán khóa thực tế (dẫn xuất từ `seed ^ buildSalt` nếu bật `perStringSeed`, hoặc gọi `Generator` nếu bật `randomKeyPerString`).
* Mã hóa mảng UTF-8 bằng `Encryption.encrypt(...)`.
* Sinh chuỗi lệnh ASM tạo mảng `long[]` (`NEWARRAY T_LONG` + `LASTORE`) hoặc `byte[]` (`NEWARRAY T_BYTE` + `BASTORE`) hoặc `LDC` Base64, đẩy tham số `seed` / `key` / `algorithm` lên stack, và chèn lệnh `INVOKESTATIC` gọi ngẫu nhiên tới 1 trong 6 hàm của `com.ep11.xxx.Runtime`.




7. **`CoreClassVisitor.kt`**
* Kế thừa `ClassVisitor` (ASM9):
* **Xử lý trường hằng số (`visitField`):** Phát hiện các trường `static final String` có thuộc tính `ConstantValue` (như `const val` trong Kotlin), gỡ bỏ giá trị hằng gốc (`value = null`) để chuỗi không còn nằm trong bảng hằng số DEX, đồng thời đẩy chuỗi lệnh giải mã + `PUTSTATIC` vào hàng đợi `fieldInitInsns`.
* **Khởi tạo lớp (`visitMethod` & `visitEnd`):** Nếu class đã có sẵn phương thức `<clinit>`, truyền `fieldInitInsns` vào `StringFogMethodVisitor` để chèn lên đầu hàm; nếu class chưa có `<clinit>`, tự động tổng hợp một hàm `<clinit>` mới trong `visitEnd()`.




8. **`MethodVisitor.kt` (`StringFogMethodVisitor`)**
* Kế thừa `MethodNode` (ASM Tree API) để phân tích toàn bộ thân phương thức trước khi xuất bytecode:
* **Thay thế `LDC` (`transformLdcConstants`):** Tìm mọi lệnh `LdcInsnNode` chứa chuỗi đạt ngưỡng và thay thế bằng danh sách lệnh từ `FogInsnEmitter`.
* **Khử đường nối chuỗi (`transformStringConcatIndy`):** Nhận diện các lệnh `invokedynamic` gọi `StringConcatFactory.makeConcatWithConstants`, phân tách mẫu `recipe` theo ký tự điều khiển `\u0001` (biến động) và `\u0002` (hằng số bootstrap), cấp phát biến cục bộ tạm từ chỉ số `maxLocals` trở đi, mã hóa từng mảnh chuỗi tĩnh và dựng lại chuỗi bằng `StringBuilder`.




9. **`MappingWriter.kt`**
* Ghi log đối chiếu dạng `ClassName#methodName [algorithm] plaintext -> ciphertextBase64` ra file văn bản. Sử dụng đồng bộ 2 lớp gồm khóa nội bộ JVM (`synchronized`) kết hợp khóa tệp cấp hệ điều hành (`FileChannel.lock()`) để đảm bảo không xung đột dữ liệu khi Gradle chạy nhiều worker song song.



---

## 6. Mở rộng thuật toán tùy chỉnh

Bạn có thể tự cài đặt thuật toán mã hóa riêng bằng cách triển khai interface `com.ep11.xxx.Byte` (yêu cầu có constructor công khai không tham số):

```java
package com.your.app.crypto;

import com.ep11.xxx.Byte;

public final class CustomCipher implements Byte {
    @Override
    public byte[] encrypt(byte[] data, byte[] key) {
        // Logic mã hóa của bạn
        return data;
    }

    @Override
    public byte[] decrypt(byte[] data, byte[] key) {
        // Logic giải mã đối xứng
        return data;
    }
}

```

Khai báo tên class trong `build.gradle.kts` và đăng ký trước khi ứng dụng sử dụng các chuỗi được mã hóa (ví dụ trong `Application.attachBaseContext` hoặc `onCreate`):

```kotlin
// build.gradle.kts
ep11xxx {
    algorithm.set("com.your.app.crypto.CustomCipher")
}

```

```java
// Application.java
com.ep11.xxx.Runtime.register("com.your.app.crypto.CustomCipher", new com.your.app.crypto.CustomCipher());

```

---

## 7. Ghi chú kỹ thuật & Giới hạn thiết kế

* **Phạm vi biến đổi (`InstrumentationScope.PROJECT`):** Plugin chỉ tác động lên mã nguồn của module hiện tại, không mã hóa lại các thư viện bên thứ ba (`AndroidX`, `OkHttp`, `Kotlin stdlib`...) để tránh phình kích thước DEX và mã hóa chồng chéo.
* **Ngưỡng bảo vệ kích thước phương thức:** Mỗi phương thức trong file `.class` có giới hạn tối đa 65535 byte bytecode. Do đó, các chuỗi quá dài (vượt quá `32000` byte UTF-8 ở chế độ `packedMode` hoặc `8000` byte ở `bytesMode`) sẽ tự động giữ nguyên dạng gốc để đảm bảo file DEX luôn hợp lệ.
* **Tương thích R8 / ProGuard:** Quá trình biến đổi bytecode của plugin diễn ra trước bước tối ưu hóa của R8. Cần giữ lại các phương thức giải mã của `com.ep11.xxx.Runtime` trong luật ProGuard (hoặc chỉ cho phép R8 làm rối tên class/hàm mà không xóa các hàm nạp chồng đang được gọi).

---

## Lịch sử phiên bản

### v1.0.0

* Phát hành phiên bản đầu tiên hoàn chỉnh kiến trúc 2 module `RunTime` (Java thuần không phụ thuộc) và `BuildTime` (AGP 8.7 / 9.2 `AsmClassVisitorFactory`).
* Tích hợp thuật toán mã hóa luồng ARX + Xoroshiro128+ kèm Nonce 32-bit và Ciphertext Feedback (`Encryption.java`).
* Hỗ trợ nén mảng `long[]` (`packedMode`), dẫn xuất khóa 64-bit từng chuỗi qua thanh ghi (`perStringSeed` + `buildSalt`) và phân phối đa hình 6 cổng gọi (`polymorphicDispatch`).
* Bao phủ đầy đủ chuỗi hằng `LDC`, nối chuỗi động `invokedynamic` (`makeConcatWithConstants`) và trường hằng số tĩnh `ConstantValue` (`<clinit>` injection).