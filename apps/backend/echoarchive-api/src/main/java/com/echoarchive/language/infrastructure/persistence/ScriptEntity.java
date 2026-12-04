package com.echoarchive.language.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "scripts")
public class ScriptEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(name = "unicode_script")
    private String unicodeScript;

    @Column(name = "right_to_left", nullable = false)
    private boolean rightToLeft;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUnicodeScript() { return unicodeScript; }
    public void setUnicodeScript(String unicodeScript) { this.unicodeScript = unicodeScript; }
    public boolean isRightToLeft() { return rightToLeft; }
    public void setRightToLeft(boolean rightToLeft) { this.rightToLeft = rightToLeft; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
