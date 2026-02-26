package com.mycompany.sentry.util;

import java.util.Base64;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

public class GenerateJwtSecret {
    public static void main(String[] args) throws Exception {
        KeyGenerator keyGen = KeyGenerator.getInstance("HmacSHA256");
        keyGen.init(256); // 256-bit key
        SecretKey secretKey = keyGen.generateKey();

        String base64Secret = Base64.getEncoder().encodeToString(secretKey.getEncoded());
        System.out.println("✅ Your JWT Secret Key:");
        System.out.println(base64Secret);
    }
}
