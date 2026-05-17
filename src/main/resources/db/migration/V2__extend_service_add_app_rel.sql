ALTER TABLE services
    ADD COLUMN protocol         VARCHAR(8)   NULL AFTER description,
    ADD COLUMN current_version  VARCHAR(63)  NULL AFTER protocol,
    ADD COLUMN current_image    VARCHAR(512) NULL AFTER current_version,
    ADD COLUMN desired_replicas INT          NOT NULL DEFAULT 0 AFTER current_image;

CREATE TABLE IF NOT EXISTS application_service_rel (
    id              VARCHAR(36) NOT NULL,
    application_id  VARCHAR(36) NOT NULL,
    service_id      VARCHAR(36) NOT NULL,
    created_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_app_svc_rel (application_id, service_id),
    KEY idx_app_svc_rel_service_id (service_id)
);

CREATE TABLE IF NOT EXISTS entries (
    id              VARCHAR(36)  NOT NULL,
    service_id      VARCHAR(36)  NOT NULL,
    namespace       VARCHAR(63)  NOT NULL,
    name            VARCHAR(63)  NOT NULL,
    host            VARCHAR(255) NOT NULL,
    path            VARCHAR(255) NOT NULL DEFAULT '/',
    port            INT          NOT NULL DEFAULT 80,
    protocol        VARCHAR(8)   NOT NULL DEFAULT 'HTTP',
    tls             TINYINT(1)   NOT NULL DEFAULT 0,
    enabled         TINYINT(1)   NOT NULL DEFAULT 1,
    created_by      VARCHAR(128) NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_entries_host_path (host, path),
    KEY idx_entries_service_id (service_id),
    KEY idx_entries_namespace (namespace)
);
