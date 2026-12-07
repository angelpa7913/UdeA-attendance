package com.attendance.session.application.port.out;

public interface TokenSigner {

    String sign(String data, String secret);

    boolean verify(String data, String signature, String secret);
}
