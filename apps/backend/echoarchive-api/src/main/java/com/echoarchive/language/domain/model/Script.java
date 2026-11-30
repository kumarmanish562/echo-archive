package com.echoarchive.language.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Script domain model (writing system)
 */
public class Script {
    private final UUID id;
    private final String code;
    private final String name;
    private final String unicodeScript;
    private final boolean rightToLeft;
    private final Instant createdAt;

    private Script(Builder builder) {
        this.id = builder.id;
        this.code = builder.code;
        this.name = builder.name;
        this.unicodeScript = builder.unicodeScript;
        this.rightToLeft = builder.rightToLeft;
        this.createdAt = builder.createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getUnicodeScript() {
        return unicodeScript;
    }

    public boolean isRightToLeft() {
        return rightToLeft;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private String code;
        private String name;
        private String unicodeScript;
        private boolean rightToLeft = false;
        private Instant createdAt;

        public Builder id(UUID id) {
            this.id = id;
            return this;
        }

        public Builder code(String code) {
            this.code = code;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder unicodeScript(String unicodeScript) {
            this.unicodeScript = unicodeScript;
            return this;
        }

        public Builder rightToLeft(boolean rightToLeft) {
            this.rightToLeft = rightToLeft;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Script build() {
            return new Script(this);
        }
    }
}
