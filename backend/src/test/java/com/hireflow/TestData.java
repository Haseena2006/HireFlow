package com.hireflow;

import com.hireflow.domain.Role;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import com.hireflow.security.UserPrincipal;
import java.nio.charset.StandardCharsets;

/** Small factory helpers shared by unit tests. */
public final class TestData {

    private TestData() { }

    /** Smallest byte sequence the upload validator accepts as a PDF. */
    public static byte[] pdfBytes() {
        return "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\ntrailer\n<< /Root 1 0 R >>\n%%EOF\n"
                .getBytes(StandardCharsets.ISO_8859_1);
    }

    public static User user(Long id, String email, RoleName role) {
        Role r = new Role();
        r.setName(role);
        User u = new User();
        u.setId(id);
        u.setFullName("User " + id);
        u.setEmail(email);
        u.setPasswordHash("hash");
        u.setRole(r);
        u.setEnabled(true);
        return u;
    }

    public static UserPrincipal principal(Long id, RoleName role) {
        return new UserPrincipal(id, "User " + id, "user" + id + "@example.com", "hash", role, true, 0);
    }
}
