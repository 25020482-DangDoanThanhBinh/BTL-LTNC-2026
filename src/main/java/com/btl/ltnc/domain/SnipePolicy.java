package com.btl.ltnc.domain;

import java.time.Duration;

/** Luat anti-sniping: dat gia khi con khong qua window thi cong them extension, toi da maxExtensions lan. */
public record SnipePolicy(Duration window, Duration extension, int maxExtensions) {
    /** Con tu 2 phut tro xuong thi cong them 2 phut, toi da 5 lan. */
    public static final SnipePolicy DEFAULT = new SnipePolicy(Duration.ofMinutes(2), Duration.ofMinutes(2), 5);

    public SnipePolicy {
        if (window.isNegative() || extension.isNegative() || extension.isZero() || maxExtensions < 0) {
            throw new IllegalArgumentException("Luat gia han khong hop le");
        }
    }
}
