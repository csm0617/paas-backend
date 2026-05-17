CREATE TABLE IF NOT EXISTS services (
  id              VARCHAR(36)  NOT NULL,
  namespace       VARCHAR(63)  NOT NULL,
  name            VARCHAR(63)  NOT NULL,
  description     VARCHAR(512) NULL,
  created_by      VARCHAR(128) NULL,
  created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_services_namespace_name (namespace, name)
);

CREATE TABLE IF NOT EXISTS service_ports (
  id          VARCHAR(36) NOT NULL,
  service_id  VARCHAR(36) NOT NULL,
  port        INT         NOT NULL,
  protocol    VARCHAR(8)  NOT NULL,
  created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_service_ports_svc_port_proto (service_id, port, protocol),
  KEY idx_service_ports_service_id (service_id)
);

CREATE TABLE IF NOT EXISTS service_release_seq (
  service_id  VARCHAR(36) NOT NULL,
  next_seq    BIGINT      NOT NULL,
  updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (service_id)
);

CREATE TABLE IF NOT EXISTS releases (
  id                           VARCHAR(36)   NOT NULL,
  service_id                   VARCHAR(36)   NOT NULL,
  seq                          BIGINT        NOT NULL,
  strategy                     VARCHAR(32)   NOT NULL,
  status                       VARCHAR(32)   NOT NULL,
  deployment_id                VARCHAR(64)   NULL,
  status_reason                VARCHAR(64)   NULL,
  status_message               VARCHAR(1024) NULL,
  started_at                   TIMESTAMP     NULL,
  finished_at                  TIMESTAMP     NULL,
  created_by                   VARCHAR(128)  NULL,
  created_at                   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  rolled_back_from_release_id  VARCHAR(36)   NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_releases_service_seq (service_id, seq),
  KEY idx_releases_service_id (service_id),
  KEY idx_releases_rolled_back_from (rolled_back_from_release_id)
);

CREATE TABLE IF NOT EXISTS release_versions (
  id               VARCHAR(36)  NOT NULL,
  release_id       VARCHAR(36)  NOT NULL,
  version_name     VARCHAR(63)  NOT NULL,
  image            VARCHAR(512) NOT NULL,
  replicas         INT          NOT NULL,
  requests_cpu     VARCHAR(32)  NULL,
  requests_memory  VARCHAR(32)  NULL,
  limits_cpu       VARCHAR(32)  NULL,
  limits_memory    VARCHAR(32)  NULL,
  created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_release_versions_release_version (release_id, version_name),
  KEY idx_release_versions_release_id (release_id)
);
