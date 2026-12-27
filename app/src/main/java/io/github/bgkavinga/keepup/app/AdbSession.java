package io.github.bgkavinga.keepup.app;

import android.os.Build;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.util.Date;

import io.github.muntashirakon.adb.AbsAdbConnectionManager;
import io.github.muntashirakon.adb.AdbStream;

/** One setup session. The key exists only in memory, so access ends when setup finishes. */
final class AdbSession extends AbsAdbConnectionManager {
    private final PrivateKey key;
    private final Certificate certificate;

    AdbSession() throws Exception {
        setApi(Build.VERSION.SDK_INT);
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        KeyPair pair = g.generateKeyPair();
        key = pair.getPrivate();
        X500Name name = new X500Name("CN=KeepUp setup");
        long now = System.currentTimeMillis();
        X509v3CertificateBuilder b = new JcaX509v3CertificateBuilder(name, BigInteger.valueOf(now),
                new Date(now - 86400000L), new Date(now + 86400000L), name, pair.getPublic());
        byte[] der = b.build(new JcaContentSignerBuilder("SHA256withRSA").build(key)).getEncoded();
        certificate = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(der));
    }

    @Override protected PrivateKey getPrivateKey() { return key; }
    @Override protected Certificate getCertificate() { return certificate; }
    @Override protected String getDeviceName() { return "KeepUp setup"; }

    /** Runs one command as the shell user, optionally sending data to it, and returns its output. */
    String run(String command, byte[] input) throws IOException, InterruptedException {
        try (AdbStream s = openStream("exec:" + command + " 2>&1")) {
            if (input != null) {
                OutputStream o = s.openOutputStream();
                o.write(input);
                o.flush();
            }
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            InputStream in = s.openInputStream();
            try {
                for (int n; (n = in.read(buf)) > 0; ) all.write(buf, 0, n);
            } catch (IOException closed) {
                // The command ending also closes the stream; its output so far is what matters.
            }
            return new String(all.toByteArray(), StandardCharsets.UTF_8).trim();
        }
    }
}
