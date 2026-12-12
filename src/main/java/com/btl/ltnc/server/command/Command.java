package com.btl.ltnc.server.command;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.server.ClientContext;
import java.io.Serializable;

/** Xu ly mot loai lenh. */
public interface Command<R extends Request> {
    Serializable execute(R request, ClientContext client) throws Exception;
}
