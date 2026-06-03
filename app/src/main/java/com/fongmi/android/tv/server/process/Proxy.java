package com.fongmi.android.tv.server.process;

import com.fongmi.android.tv.api.loader.BaseLoader;
import com.fongmi.android.tv.server.Nano;
import com.fongmi.android.tv.server.impl.Process;

import java.io.InputStream;
import java.util.Map;

import fi.iki.elonen.NanoHTTPD;
import fi.iki.elonen.NanoHTTPD.IHTTPSession;
import fi.iki.elonen.NanoHTTPD.Response;
import fi.iki.elonen.NanoHTTPD.Response.Status;

public class Proxy implements Process {

    @Override
    public boolean isRequest(IHTTPSession session, String url) {
        return url.startsWith("/proxy");
    }

    @Override
    public Response doResponse(IHTTPSession session, String url, Map<String, String> files) {
        try {
            Map<String, String> params = session.getParms();
            params.putAll(session.getHeaders());
            params.putAll(files);
            Object[] rs = BaseLoader.get().proxy(params);
            if (rs == null || rs.length == 0 || rs[0] == null) return Nano.error(Status.NOT_FOUND, "");
            if (rs[0] instanceof Response) return (Response) rs[0];
            if (rs.length < 3 || !(rs[0] instanceof Integer) || !(rs[2] instanceof InputStream)) return Nano.error(Status.INTERNAL_ERROR, "");
            Status status = Status.lookup((Integer) rs[0]);
            if (status == null) status = Status.INTERNAL_ERROR;
            String mime = rs[1] instanceof String ? (String) rs[1] : NanoHTTPD.MIME_PLAINTEXT;
            Response response = NanoHTTPD.newChunkedResponse(status, mime, (InputStream) rs[2]);
            if (rs.length > 3 && rs[3] != null) for (Map.Entry<String, String> entry : ((Map<String, String>) rs[3]).entrySet()) response.addHeader(entry.getKey(), entry.getValue());
            return response;
        } catch (Throwable e) {
            e.printStackTrace();
            return Nano.error(e.getMessage());
        }
    }
}
