-- 鏍稿績涓氬姟琛ㄥ垵濮嬪寲鑴氭湰
-- 鍖呭惈锛歴ys_user銆乻upplier銆乧ontract 鍙婂叾鍏宠仈琛?
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    username VARCHAR(64) NOT NULL COMMENT '鐧诲綍璐﹀彿',
    password VARCHAR(255) NOT NULL COMMENT '瀵嗙爜鍝堝笇',
    real_name VARCHAR(64) NOT NULL COMMENT '濮撳悕',
    phone VARCHAR(32) DEFAULT NULL COMMENT '鎵嬫満鍙?,
    email VARCHAR(128) DEFAULT NULL COMMENT '閭',
    user_type VARCHAR(32) NOT NULL COMMENT '鐢ㄦ埛绫诲瀷锛欰DMIN/BUYER/SUPPLIER',
    account_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '璐﹀彿鐘舵€侊細ACTIVE/FROZEN/DISABLED',
    supplier_id BIGINT DEFAULT NULL COMMENT '鍏宠仈渚涘簲鍟咺D锛屼緵搴斿晢璐﹀彿鏃朵娇鐢?,
    last_login_time DATETIME DEFAULT NULL COMMENT '鏈€鍚庣櫥褰曟椂闂?,
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    UNIQUE KEY uk_sys_user_username (username),
    KEY idx_sys_user_supplier_id (supplier_id),
    KEY idx_sys_user_status (account_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='绯荤粺鐢ㄦ埛琛?;

CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    role_code VARCHAR(64) NOT NULL COMMENT '瑙掕壊缂栫爜',
    role_name VARCHAR(64) NOT NULL COMMENT '瑙掕壊鍚嶇О',
    role_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '瑙掕壊鐘舵€侊細ACTIVE/DISABLED',
    remark VARCHAR(255) DEFAULT NULL COMMENT '澶囨敞',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    UNIQUE KEY uk_sys_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='绯荤粺瑙掕壊琛?;

CREATE TABLE IF NOT EXISTS sys_user_role (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    user_id BIGINT NOT NULL COMMENT '鐢ㄦ埛ID',
    role_id BIGINT NOT NULL COMMENT '瑙掕壊ID',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    UNIQUE KEY uk_sys_user_role (user_id, role_id),
    KEY idx_sys_user_role_user_id (user_id),
    KEY idx_sys_user_role_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='鐢ㄦ埛瑙掕壊鍏宠仈琛?;

CREATE TABLE IF NOT EXISTS supplier (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    supplier_code VARCHAR(64) NOT NULL COMMENT '渚涘簲鍟嗙紪鍙?,
    supplier_name VARCHAR(128) NOT NULL COMMENT '渚涘簲鍟嗗悕绉?,
    credit_code VARCHAR(64) NOT NULL COMMENT '缁熶竴绀句細淇＄敤浠ｇ爜',
    contact_person VARCHAR(64) DEFAULT NULL COMMENT '鑱旂郴浜?,
    contact_phone VARCHAR(32) DEFAULT NULL COMMENT '鑱旂郴鐢佃瘽',
    contact_email VARCHAR(128) DEFAULT NULL COMMENT '鑱旂郴閭',
    main_products VARCHAR(255) DEFAULT NULL COMMENT '涓昏惀浜у搧',
    legal_representative VARCHAR(64) DEFAULT NULL COMMENT '娉曞畾浠ｈ〃浜?,
    registered_capital DECIMAL(18,2) DEFAULT NULL COMMENT '娉ㄥ唽璧勬湰(涓囧厓)',
    address VARCHAR(255) DEFAULT NULL COMMENT '鍦板潃',
    supplier_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '渚涘簲鍟嗙姸鎬侊細PENDING/APPROVED/REJECTED/FROZEN',
    risk_level VARCHAR(32) NOT NULL DEFAULT 'LOW' COMMENT '椋庨櫓绛夌骇锛歀OW/MEDIUM/HIGH',
    risk_score DECIMAL(5,2) NOT NULL DEFAULT 0.00 COMMENT '椋庨櫓璇勫垎',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    UNIQUE KEY uk_supplier_code (supplier_code),
    UNIQUE KEY uk_supplier_credit_code (credit_code),
    KEY idx_supplier_name (supplier_name),
    KEY idx_supplier_status (supplier_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渚涘簲鍟嗘。妗堣〃';

CREATE TABLE IF NOT EXISTS supplier_qualification (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    supplier_id BIGINT NOT NULL COMMENT '渚涘簲鍟咺D',
    qualification_type VARCHAR(64) NOT NULL COMMENT '璧勮川绫诲瀷',
    qualification_name VARCHAR(128) NOT NULL COMMENT '璧勮川鍚嶇О',
    certificate_no VARCHAR(128) DEFAULT NULL COMMENT '璇佷功缂栧彿',
    valid_from DATE DEFAULT NULL COMMENT '鐢熸晥鏃ユ湡',
    valid_to DATE DEFAULT NULL COMMENT '鍒版湡鏃ユ湡',
    qualification_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '璧勮川鐘舵€侊細PENDING/VALID/EXPIRING/EXPIRED',
    file_url VARCHAR(255) DEFAULT NULL COMMENT '璧勮川鏂囦欢鍦板潃',
    file_type VARCHAR(16) DEFAULT NULL COMMENT '鏂囦欢绫诲瀷:jpg/png/pdf',
    extracted_data JSON DEFAULT NULL COMMENT 'OCR缁撴瀯鍖栫粨鏋?浜哄伐纭鍚?',
    audit_by BIGINT DEFAULT NULL COMMENT '瀹℃牳浜篒D(閫昏緫鍏宠仈 sys_user.id)',
    audit_time DATETIME DEFAULT NULL COMMENT '瀹℃牳鏃堕棿',
    audit_remark VARCHAR(512) DEFAULT NULL COMMENT '瀹℃牳澶囨敞',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    KEY idx_supplier_qualification_supplier_id (supplier_id),
    KEY idx_supplier_qualification_status (qualification_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渚涘簲鍟嗚祫璐ㄨ〃';

CREATE TABLE IF NOT EXISTS contract (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    contract_no VARCHAR(64) NOT NULL COMMENT '鍚堝悓缂栧彿',
    contract_name VARCHAR(128) NOT NULL COMMENT '鍚堝悓鍚嶇О',
    contract_type VARCHAR(64) DEFAULT NULL COMMENT '鍚堝悓绫诲瀷',
    supplier_id BIGINT NOT NULL COMMENT '鍏宠仈渚涘簲鍟咺D',
    contract_amount DECIMAL(18,2) DEFAULT NULL COMMENT '鍚堝悓閲戦',
    signing_date DATE DEFAULT NULL COMMENT '绛捐鏃ユ湡',
    effective_date DATE DEFAULT NULL COMMENT '鐢熸晥鏃ユ湡',
    expiry_date DATE DEFAULT NULL COMMENT '鍒版湡鏃ユ湡',
    contract_status VARCHAR(32) NOT NULL DEFAULT 'DRAFT' COMMENT '鍚堝悓鐘舵€侊細DRAFT/ACTIVE/EXPIRED/TERMINATED',
    review_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '瀹℃煡鐘舵€侊細PENDING/AI_REVIEWED/MANUAL_REVIEW/APPROVED',
    file_url VARCHAR(255) DEFAULT NULL COMMENT '鍚堝悓鏂囦欢鍦板潃',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    UNIQUE KEY uk_contract_no (contract_no),
    KEY idx_contract_supplier_id (supplier_id),
    KEY idx_contract_status (contract_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='鍚堝悓涓昏〃';

CREATE TABLE IF NOT EXISTS contract_review_record (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    contract_id BIGINT NOT NULL COMMENT '鍚堝悓ID',
    review_type VARCHAR(32) NOT NULL COMMENT '瀹℃煡绫诲瀷锛欰I/MANUAL',
    review_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '瀹℃煡鐘舵€侊細PENDING/PASSED/REJECTED',
    risk_level VARCHAR(32) NOT NULL DEFAULT 'LOW' COMMENT '椋庨櫓绛夌骇锛歀OW/MEDIUM/HIGH',
    review_summary VARCHAR(500) DEFAULT NULL COMMENT '瀹℃煡缁撹鎽樿',
    risk_points JSON DEFAULT NULL COMMENT '缁撴瀯鍖栭闄╃偣:绫诲瀷/瀹氫綅/璇存槑/寤鸿',
    reviewer_id BIGINT DEFAULT NULL COMMENT '瀹℃煡浜篒D',
    reviewed_time DATETIME DEFAULT NULL COMMENT '瀹℃煡鏃堕棿',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    KEY idx_contract_review_record_contract_id (contract_id),
    KEY idx_contract_review_record_status (review_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='鍚堝悓瀹℃煡璁板綍琛?;

CREATE TABLE IF NOT EXISTS sys_permission (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    parent_id BIGINT DEFAULT NULL COMMENT '涓婄骇鏉冮檺/鑿滃崟ID(閫昏緫鍏宠仈 sys_permission.id)',
    permission_code VARCHAR(128) NOT NULL COMMENT '鏉冮檺缂栫爜,濡?supplier:create',
    permission_name VARCHAR(128) NOT NULL COMMENT '鏉冮檺/鑿滃崟鍚嶇О',
    permission_type VARCHAR(16) NOT NULL COMMENT '绫诲瀷:MENU/BUTTON/API',
    resource_scope VARCHAR(64) DEFAULT NULL COMMENT '璧勬簮鑼冨洿,濡?supplier',
    action_scope VARCHAR(64) DEFAULT NULL COMMENT '鍔ㄤ綔鑼冨洿,濡?read/audit',
    path VARCHAR(255) DEFAULT NULL COMMENT '鑿滃崟璺敱鎴栨帴鍙ｈ矾寰?,
    sort INT NOT NULL DEFAULT 0 COMMENT '鎺掑簭',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    UNIQUE KEY uk_sys_permission_code (permission_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='鏉冮檺(鍚彍鍗?';

CREATE TABLE IF NOT EXISTS sys_role_permission (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    role_id BIGINT NOT NULL COMMENT '瑙掕壊ID(閫昏緫鍏宠仈 sys_role.id)',
    permission_id BIGINT NOT NULL COMMENT '鏉冮檺ID(閫昏緫鍏宠仈 sys_permission.id)',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    UNIQUE KEY uk_sys_role_permission (role_id, permission_id),
    KEY idx_srp_permission (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='瑙掕壊鏉冮檺鍏宠仈';

CREATE TABLE IF NOT EXISTS sys_department (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    dept_code VARCHAR(64) NOT NULL COMMENT '閮ㄩ棬缂栫爜',
    dept_name VARCHAR(128) NOT NULL COMMENT '閮ㄩ棬鍚嶇О',
    parent_id BIGINT DEFAULT NULL COMMENT '涓婄骇閮ㄩ棬ID(閫昏緫鍏宠仈 sys_department.id)',
    sort INT NOT NULL DEFAULT 0 COMMENT '鎺掑簭',
    dept_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '鐘舵€?ACTIVE/DISABLED',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    UNIQUE KEY uk_sys_department_code (dept_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='閮ㄩ棬';

CREATE TABLE IF NOT EXISTS supplier_risk_warning (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    supplier_id BIGINT DEFAULT NULL COMMENT '渚涘簲鍟咺D(閫昏緫鍏宠仈 supplier.id)',
    biz_type VARCHAR(32) NOT NULL COMMENT '鏉ユ簮绫诲瀷:QUALIFICATION/CONTRACT',
    biz_id BIGINT DEFAULT NULL COMMENT '鏉ユ簮瀵硅薄ID(璧勮川鎴栧悎鍚宨d,閫昏緫鍏宠仈)',
    warning_type VARCHAR(32) NOT NULL COMMENT '棰勮绫诲瀷:EXPIRING/EXPIRED绛?,
    warning_level VARCHAR(16) DEFAULT NULL COMMENT '棰勮绾у埆',
    warning_content VARCHAR(512) DEFAULT NULL COMMENT '棰勮鍐呭',
    warning_status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '澶勭悊鐘舵€?PENDING/PROCESSED',
    trigger_time DATETIME DEFAULT NULL COMMENT '瑙﹀彂鏃堕棿',
    processed_by BIGINT DEFAULT NULL COMMENT '澶勭悊浜篒D',
    processed_time DATETIME DEFAULT NULL COMMENT '澶勭悊鏃堕棿',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    KEY idx_supplier_risk_warning_supplier (supplier_id),
    KEY idx_supplier_risk_warning_biz (biz_type, biz_id),
    KEY idx_supplier_risk_warning_status (warning_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渚涘簲鍟嗛闄╅璀﹁褰?;

CREATE TABLE IF NOT EXISTS supplier_performance (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    supplier_id BIGINT NOT NULL COMMENT '渚涘簲鍟咺D(閫昏緫鍏宠仈 supplier.id)',
    score DECIMAL(5,2) DEFAULT NULL COMMENT '缁╂晥璇勫垎',
    performance_level VARCHAR(16) DEFAULT NULL COMMENT '缁╂晥绛夌骇',
    evaluation_dimension VARCHAR(64) DEFAULT NULL COMMENT '璇勪及缁村害',
    evaluation_remark VARCHAR(512) DEFAULT NULL COMMENT '璇存槑/鎵ｅ垎鍘熷洜',
    evaluator VARCHAR(64) DEFAULT NULL COMMENT '璇勪及浜?,
    evaluation_time DATETIME DEFAULT NULL COMMENT '璇勪及鏃堕棿',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    KEY idx_supplier_performance_supplier (supplier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渚涘簲鍟嗙哗鏁堣瘎浼拌褰?;

CREATE TABLE IF NOT EXISTS supplier_risk_assessment (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    supplier_id BIGINT NOT NULL COMMENT '渚涘簲鍟咺D(閫昏緫鍏宠仈 supplier.id)',
    risk_score DECIMAL(5,2) DEFAULT NULL COMMENT '椋庨櫓璇勫垎',
    risk_level VARCHAR(16) DEFAULT NULL COMMENT '椋庨櫓绛夌骇:HIGH/MEDIUM/LOW',
    risk_basis TEXT DEFAULT NULL COMMENT '椋庨櫓璇勫垎渚濇嵁',
    qualification_status_snapshot VARCHAR(512) DEFAULT NULL COMMENT '璧勮川鐘舵€佸揩鐓?,
    performance_snapshot VARCHAR(512) DEFAULT NULL COMMENT '缁╂晥蹇収',
    contract_fulfillment_snapshot VARCHAR(512) DEFAULT NULL COMMENT '鍚堝悓灞ョ害蹇収',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    KEY idx_supplier_risk_assessment_supplier (supplier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渚涘簲鍟嗛闄╄瘎浼拌褰?;

CREATE TABLE IF NOT EXISTS contract_fulfillment_record (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    contract_id BIGINT NOT NULL COMMENT '鍚堝悓ID(閫昏緫鍏宠仈 contract.id)',
    fulfillment_status VARCHAR(32) DEFAULT NULL COMMENT '灞ョ害鐘舵€?,
    planned_date DATE DEFAULT NULL COMMENT '璁″垝鏃ユ湡',
    actual_date DATE DEFAULT NULL COMMENT '瀹為檯鏃ユ湡',
    fulfillment_remark VARCHAR(512) DEFAULT NULL COMMENT '灞ョ害璇存槑',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    KEY idx_contract_fulfillment_contract (contract_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='鍚堝悓灞ョ害/灞ヨ璁″垝璁板綍';

CREATE TABLE IF NOT EXISTS ai_parse_result (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    biz_type VARCHAR(32) NOT NULL COMMENT '涓氬姟绫诲瀷:QUALIFICATION/CONTRACT',
    biz_id BIGINT NOT NULL COMMENT '涓氬姟瀵硅薄ID(閫昏緫鍏宠仈)',
    source_file_id BIGINT DEFAULT NULL COMMENT '鏉ユ簮鏂囦欢ID',
    engine_type VARCHAR(32) DEFAULT NULL COMMENT '寮曟搸绫诲瀷:OCR/NLP',
    parsed_result JSON DEFAULT NULL COMMENT 'AI瑙ｆ瀽鍘熷缁撴灉',
    confidence DECIMAL(5,4) DEFAULT NULL COMMENT '缃俊搴?,
    parse_status VARCHAR(16) DEFAULT NULL COMMENT '瑙ｆ瀽鐘舵€?,
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    KEY idx_ai_parse_biz (biz_type, biz_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI瑙ｆ瀽缁撴灉';

CREATE TABLE IF NOT EXISTS ai_task (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    task_type VARCHAR(32) NOT NULL COMMENT '浠诲姟绫诲瀷:OCR/NLP/EMBEDDING',
    biz_type VARCHAR(32) DEFAULT NULL COMMENT '涓氬姟绫诲瀷',
    biz_id BIGINT DEFAULT NULL COMMENT '涓氬姟瀵硅薄ID',
    task_status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '鐘舵€?PENDING/RUNNING/SUCCESS/FAILED',
    retry_count INT NOT NULL DEFAULT 0 COMMENT '閲嶈瘯娆℃暟',
    start_time DATETIME DEFAULT NULL COMMENT '寮€濮嬫椂闂?,
    end_time DATETIME DEFAULT NULL COMMENT '缁撴潫鏃堕棿',
    error_message VARCHAR(1024) DEFAULT NULL COMMENT '閿欒淇℃伅',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '鏇存柊鏃堕棿',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '閫昏緫鍒犻櫎:0鏈垹/1宸插垹',
    KEY idx_ai_task_biz (biz_type, biz_id),
    KEY idx_ai_task_status (task_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI浠诲姟璁板綍';

CREATE TABLE IF NOT EXISTS operation_log (
    id BIGINT PRIMARY KEY COMMENT '涓婚敭ID',
    operator_id BIGINT DEFAULT NULL COMMENT '鎿嶄綔浜篒D(閫昏緫鍏宠仈 sys_user.id)',
    operator_role VARCHAR(64) DEFAULT NULL COMMENT '鎿嶄綔浜鸿鑹?,
    operation_type VARCHAR(64) NOT NULL COMMENT '鎿嶄綔绫诲瀷:LOGIN/AUDIT/REVIEW绛?,
    biz_type VARCHAR(32) DEFAULT NULL COMMENT '涓氬姟绫诲瀷',
    biz_id BIGINT DEFAULT NULL COMMENT '涓氬姟瀵硅薄ID',
    before_value TEXT DEFAULT NULL COMMENT '鍙樻洿鍓嶅€?,
    after_value TEXT DEFAULT NULL COMMENT '鍙樻洿鍚庡€?,
    operation_result VARCHAR(16) DEFAULT NULL COMMENT '缁撴灉:SUCCESS/FAIL',
    fail_reason VARCHAR(512) DEFAULT NULL COMMENT '澶辫触鍘熷洜',
    operation_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鎿嶄綔鏃堕棿',
    trace_id VARCHAR(64) DEFAULT NULL COMMENT '閾捐矾杩借釜ID',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '鍒涘缓鏃堕棿',
    KEY idx_operation_log_operator (operator_id),
    KEY idx_operation_log_biz (biz_type, biz_id),
    KEY idx_operation_log_time (operation_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='鎿嶄綔鏃ュ織(杩藉姞鍨?';

