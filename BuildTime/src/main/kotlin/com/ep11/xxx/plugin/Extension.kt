package com.ep11.xxx.plugin

import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property

abstract class Extension {

    abstract val enabled: Property<Boolean>

    abstract val algorithm: Property<String>

    abstract val key: Property<String>

    abstract val fogPackages: ListProperty<String>

    abstract val excludePackages: ListProperty<String>

    abstract val minLength: Property<Int>

    abstract val bytesMode: Property<Boolean>

    /** Nén dữ liệu mã hóa thành mảng long[] (giảm ~8x lệnh DEX, xóa mẫu new byte[]). */
    abstract val packedMode: Property<Boolean>

    /** Khóa nguyên thủy 64-bit (long) ngẫu nhiên từng chuỗi truyền qua thanh ghi, không tạo const-string. */
    abstract val perStringSeed: Property<Boolean>

    /** Phân phối ngẫu nhiên lệnh gọi qua nhiều cổng giải mã nạp chồng trong Runtime. */
    abstract val polymorphicDispatch: Property<Boolean>

    /** Muối 64-bit trộn vào dẫn xuất khóa cho mỗi lần build. */
    abstract val buildSalt: Property<Long>

    abstract val randomKeyPerString: Property<Boolean>

    abstract val randomKeyLength: Property<Int>

    abstract val mappingEnabled: Property<Boolean>
}