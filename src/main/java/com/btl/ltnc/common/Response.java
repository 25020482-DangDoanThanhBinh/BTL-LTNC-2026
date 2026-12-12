package com.btl.ltnc.common;

import java.io.Serializable;

/** Phan hoi cho mot lenh; error khac null nghia la that bai. */
public record Response(long requestId, String error, Serializable data) implements Serializable {
}
