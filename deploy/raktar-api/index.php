<?php

date_default_timezone_set('Europe/Budapest');

define('API_DB_HOST', 'borota-k.hu');
define('API_DB_NAME', 'borotakh_vallalat');
define('API_DB_USER', 'borotakh_root');
define('API_DB_PASS', 'Borota12');
define('API_TOKEN_SECRET', 'borota-raktar-public-api-2026-05-12');
define('API_DOC_ROOT', '/../admin/munkak');
/**
 * Mobil Google Drive logikai útvonal (Saját meghajtó gyökérétől).
 * - API_DRIVE_LOGICAL_PREFIX: pl. Borota KFT
 * - API_DRIVE_USE_MUNKAK_SEGMENT: true → …/Munkák/general/munka (régi desktop szerkezet)
 * - API_DRIVE_SEGMENT_MIDDLE: opcionális szegmens a prefix és a general/munka között (pl. Documents/Munkák)
 * - API_DRIVE_SEGMENT_MIDDLE_FOR_GENERALS_ONLY: vesszővel elválasztott general_mappa nevek; ha üres,
 *   és a köztes szegmens nem üres, minden generál megkapja. Ha nem üres, csak a felsorolt generálok.
 */
define('API_DRIVE_LOGICAL_PREFIX', 'Borota KFT');
define('API_DRIVE_USE_MUNKAK_SEGMENT', false);
define('API_DRIVE_SEGMENT_MIDDLE', 'Documents/Munkák');
/** Üres = minden generál kapja a köztes szegmenst, kivéve az exclude listát. */
define('API_DRIVE_SEGMENT_MIDDLE_FOR_GENERALS_ONLY', '');
/** Ezek a general_mappa értékek NEM kapják a Documents/Munkák szegmenst (pl. raktári fa). */
define('API_DRIVE_SEGMENT_MIDDLE_EXCLUDE_GENERALS', 'Raktár-Raktár-Munkák,Raktar-Raktar-Munkak,Raktár-Raktár-Munkák-Munkák,Raktar-Raktar-Munkak-Munkak');

header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Headers: Authorization, Content-Type');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');

if (request_method() === 'OPTIONS') {
    http_response_code(204);
    exit;
}

try {
    $db = db();
    ensure_schema($db);

    $path = request_path();
    $method = request_method();

    if ($path === '/api/mobile/health') {
        json_response(200, array(
            'ok' => true,
            'service' => 'raktar-api',
            'host' => 'borotakft.hu'
        ));
    }

    if ($path === '/api/mobile/auth/login') {
        require_method('POST');
        $body = read_json_body();
        $userName = first_non_blank(array(
            text(get_value($body, 'user_name')),
            text(get_value($body, 'userName'))
        ));
        $deviceId = first_non_blank(array(
            text(get_value($body, 'device_id')),
            text(get_value($body, 'deviceId')),
            'android-unknown'
        ));
        $user = mobile_find_employee($db, $userName);
        if (!$user) {
            json_response(401, array('ok' => false, 'error' => 'Ismeretlen felhasznalo'));
        }
        json_response(200, array(
            'ok' => true,
            'token' => issue_token($user['id'], $user['nev'], $deviceId),
            'user' => $user,
            'device_id' => $deviceId
        ));
    }

    $segments = path_segments($path);

    // Rajz előnézet (desktop háttér): GET nyilvános, POST sync kulcs
    if (count($segments) >= 5 && $segments[0] === 'api' && $segments[1] === 'mobile' && $segments[2] === 'plans') {
        $rajzIdPreview = intval($segments[3]);
        if ($rajzIdPreview > 0 && isset($segments[4]) && $segments[4] === 'preview.png') {
            if (request_method() === 'POST') {
                require_icon_write_access();
                mobile_upload_plan_preview($rajzIdPreview);
            } else {
                require_method('GET');
                mobile_serve_plan_preview($rajzIdPreview);
            }
        }
    }

    // Ikon fájl: GET nyilvános (Android), POST csak sync kulcs vagy bejelentkezés
    if (count($segments) >= 4 && $segments[0] === 'api' && $segments[1] === 'mobile' && $segments[2] === 'icons' && $segments[3] !== 'index') {
        $iconFile = $segments[3];
        if (request_method() === 'POST') {
            require_icon_write_access();
            mobile_upload_plan_icon($iconFile);
        } else {
            require_method('GET');
            mobile_serve_plan_icon($db, $iconFile);
        }
    }

    $auth = require_auth();

    if ($path === '/api/mobile/jobs') {
        require_method('GET');
        json_response(200, array('ok' => true, 'items' => mobile_jobs($db, query_param('q'))));
    }

    if (count($segments) >= 4 && $segments[0] === 'api' && $segments[1] === 'mobile' && $segments[2] === 'jobs') {
        $jobId = intval($segments[3]);
        if ($jobId <= 0) {
            json_response(400, array('ok' => false, 'error' => 'Ervenytelen munka azonosito'));
        }
        if (count($segments) === 4) {
            require_method('GET');
            $job = mobile_job_detail($db, $jobId);
            if (!$job) {
                json_response(404, array('ok' => false, 'error' => 'Munka nem talalhato'));
            }
            json_response(200, array('ok' => true, 'item' => $job));
        }
        if (count($segments) === 5 && $segments[4] === 'documents') {
            require_method('GET');
            json_response(200, array('ok' => true, 'items' => list_job_documents($db, $jobId)));
        }
        if (count($segments) === 5 && $segments[4] === 'plans') {
            require_method('GET');
            $job = mobile_job_detail($db, $jobId);
            if (!$job) {
                json_response(404, array('ok' => false, 'error' => 'Munka nem talalhato'));
            }
            json_response(200, array(
                'ok' => true,
                'drive_plans_folder' => job_drive_plans_base_path($job),
                'items' => list_job_plans($db, $job, $jobId)
            ));
        }
        if (count($segments) === 5 && $segments[4] === 'photos') {
            if ($method === 'GET') {
                json_response(200, array('ok' => true, 'items' => mobile_job_photos_list($db, $jobId)));
            }
            if ($method === 'POST') {
                $body = read_json_body();
                $photo = mobile_job_photo_upload($db, $jobId, $body, text(get_value($auth, 'sub')));
                if (!$photo) {
                    json_response(400, array('ok' => false, 'error' => 'Kep mentese sikertelen'));
                }
                json_response(200, array('ok' => true, 'item' => $photo));
            }
        }
        if (count($segments) >= 6 && $segments[4] === 'photos') {
            $photoId = intval($segments[5]);
            if ($photoId <= 0) {
                json_response(400, array('ok' => false, 'error' => 'Ervenytelen kep azonosito'));
            }
            if (count($segments) === 7 && $segments[6] === 'image') {
                require_method('GET');
                mobile_serve_job_photo($db, $jobId, $photoId);
            }
            if (count($segments) === 6 && ($method === 'PATCH' || $method === 'POST')) {
                $body = read_json_body();
                $updated = mobile_job_photo_update_caption($db, $jobId, $photoId, text(get_value($body, 'caption')));
                if (!$updated) {
                    json_response(404, array('ok' => false, 'error' => 'Kep nem talalhato'));
                }
                json_response(200, array('ok' => true, 'item' => $updated));
            }
        }
    }

    if ($path === '/api/mobile/plan-tools') {
        require_method('GET');
        json_response(200, array('ok' => true, 'items' => mobile_plan_tools($db)));
    }

    if ($path === '/api/mobile/inventory/categories') {
        require_method('GET');
        json_response(200, array('ok' => true, 'items' => mobile_inventory_categories($db)));
    }

    if ($path === '/api/mobile/inventory/products') {
        require_method('GET');
        $categoryId = isset($_GET['category_id']) ? intval($_GET['category_id']) : 0;
        $query = query_param('q');
        $mode = strtolower(trim(query_param('mode')));
        if ($mode === '') {
            $mode = 'priced';
        }
        json_response(200, mobile_inventory_products($db, $categoryId, $query, $mode));
    }

    if (count($segments) >= 5 && $segments[0] === 'api' && $segments[1] === 'mobile' && $segments[2] === 'plans') {
        $rajzId = intval($segments[3]);
        if ($rajzId <= 0) {
            json_response(400, array('ok' => false, 'error' => 'Ervenytelen rajz azonosito'));
        }
        if (count($segments) === 5 && $segments[4] === 'elements') {
            if ($method === 'GET') {
                $payload = mobile_plan_elements($db, $rajzId);
                json_response(200, array_merge(array('ok' => true), $payload));
            }
            if ($method === 'POST') {
                $body = read_json_body();
                $item = mobile_plan_element_create($db, $rajzId, $body);
                if ($item === null) {
                    json_response(400, array('ok' => false, 'error' => 'Elem letrehozasa sikertelen'));
                }
                json_response(200, array('ok' => true, 'item' => $item));
            }
        }
        if (count($segments) === 6 && $segments[4] === 'elements') {
            $elemId = intval($segments[5]);
            if ($elemId <= 0) {
                json_response(400, array('ok' => false, 'error' => 'Ervenytelen elem azonosito'));
            }
            if ($method === 'PATCH') {
                $body = read_json_body();
                $item = mobile_plan_element_update($db, $rajzId, $elemId, $body);
                if ($item === null) {
                    json_response(404, array('ok' => false, 'error' => 'Elem nem talalhato'));
                }
                json_response(200, array('ok' => true, 'item' => $item));
            }
            if ($method === 'DELETE') {
                if (!mobile_plan_element_delete($db, $rajzId, $elemId)) {
                    json_response(404, array('ok' => false, 'error' => 'Elem nem talalhato'));
                }
                json_response(200, array('ok' => true));
            }
        }
        if (count($segments) === 7 && $segments[4] === 'elements' && $segments[6] === 'sync-kapcsolat') {
            $elemId = intval($segments[5]);
            if ($elemId <= 0) {
                json_response(400, array('ok' => false, 'error' => 'Ervenytelen elem azonosito'));
            }
            require_method('POST');
            if (!mobile_sync_kapcsolat_from_fal_elem($db, $rajzId, $elemId)) {
                json_response(400, array('ok' => false, 'error' => 'Kapcsolat szinkron sikertelen'));
            }
            json_response(200, array('ok' => true));
        }
        if (count($segments) === 5 && $segments[4] === 'mirror-wall' && $method === 'POST') {
            $body = read_json_body();
            $falElemId = intval(get_value($body, 'fal_elem_id'));
            if ($falElemId <= 0) {
                json_response(400, array('ok' => false, 'error' => 'Hianyzo fal_elem_id'));
            }
            $alsoFn = get_value($body, 'also_fal_nezet');
            $alsoFalNezet = ($alsoFn === null || $alsoFn === '' || intval($alsoFn) !== 0);
            $item = mobile_mirror_fal_wall($db, $rajzId, $falElemId, $alsoFalNezet);
            if ($item === null) {
                json_response(400, array('ok' => false, 'error' => 'Tukrozes sikertelen (fali szerelés fal kell)'));
            }
            json_response(200, array('ok' => true, 'item' => $item));
        }
        if (count($segments) === 6 && $segments[4] === 'fal-nezet' && $segments[5] === 'resolve') {
            require_method('GET');
            $falElemId = isset($_GET['fal_elem_id']) ? intval($_GET['fal_elem_id']) : 0;
            if ($falElemId <= 0) {
                json_response(400, array('ok' => false, 'error' => 'Hianyzo fal_elem_id'));
            }
            $payload = mobile_resolve_fal_nezet($db, $rajzId, $falElemId);
            if ($payload === null) {
                json_response(404, array('ok' => false, 'error' => 'Falnézet nem talalhato ehhez a falhoz'));
            }
            json_response(200, array_merge(array('ok' => true), $payload));
        }
    }

    if (count($segments) >= 4 && $segments[0] === 'api' && $segments[1] === 'mobile' && $segments[2] === 'icons' && $segments[3] === 'index') {
        require_method('GET');
        json_response(200, array_merge(array('ok' => true), mobile_icon_index($db)));
    }

    if (count($segments) >= 5 && $segments[0] === 'api' && $segments[1] === 'mobile' && $segments[2] === 'documents') {
        $documentId = rawurldecode($segments[3]);
        $document = resolve_document($db, $documentId);
        if (!$document) {
            json_response(404, array('ok' => false, 'error' => 'Dokumentum nem talalhato'));
        }
        if ($segments[4] === 'content') {
            require_method('GET');
            stream_document($document);
        }
        if ($segments[4] === 'annotations') {
            if ($method === 'GET') {
                json_response(200, array('ok' => true, 'items' => mobile_annotations($db, $documentId)));
            }
            if ($method === 'POST') {
                $body = read_json_body();
                $note = text(get_value($body, 'note'));
                if ($note === '') {
                    json_response(400, array('ok' => false, 'error' => 'Ures megjegyzes nem mentheto'));
                }
                $annotationId = mobile_add_annotation(
                    $db,
                    $document['munka_id'],
                    $documentId,
                    $document['name'],
                    nullable_int(get_value($body, 'page_number')),
                    nullable_float(get_value($body, 'anchor_x')),
                    nullable_float(get_value($body, 'anchor_y')),
                    $note,
                    text(get_value($auth, 'sub'))
                );
                json_response($annotationId > 0 ? 200 : 400, array(
                    'ok' => $annotationId > 0,
                    'id' => $annotationId
                ));
            }
        }
    }

    if ($path === '/api/mobile/voice/pending') {
        require_method('GET');
        json_response(200, array('ok' => true, 'items' => ai_pending_items($db)));
    }

    if ($path === '/api/mobile/voice/conversations/start') {
        require_method('POST');
        $body = read_json_body();
        $body['device_id'] = first_non_blank(array(
            text(get_value($body, 'device_id')),
            text(get_value($auth, 'device_id'))
        ));
        json_response(200, start_voice_conversation($db, $auth, $body));
    }

    if (count($segments) >= 5 && $segments[0] === 'api' && $segments[1] === 'mobile' && $segments[2] === 'voice' && $segments[3] === 'conversations') {
        $conversationId = intval($segments[4]);
        if ($conversationId <= 0) {
            json_response(400, array('ok' => false, 'error' => 'Ervenytelen beszelgetes azonosito'));
        }
        if (count($segments) === 5) {
            require_method('GET');
            json_response(200, get_voice_conversation_response($db, $conversationId, $auth));
        }
        if (count($segments) === 6 && $segments[5] === 'turn') {
            require_method('POST');
            $body = read_json_body();
            json_response(200, voice_conversation_turn($db, $conversationId, $auth, $body));
        }
        if (count($segments) === 6 && $segments[5] === 'confirm') {
            require_method('POST');
            $body = read_json_body();
            json_response(200, confirm_voice_conversation($db, $conversationId, $auth, $body));
        }
        if (count($segments) === 6 && $segments[5] === 'cancel') {
            require_method('POST');
            $body = read_json_body();
            json_response(200, cancel_voice_conversation($db, $conversationId, $auth, $body));
        }
    }

    if ($path === '/api/mobile/voice/recognitions') {
        require_method('POST');
        $body = read_json_body();
        $body['device_id'] = first_non_blank(array(
            text(get_value($body, 'device_id')),
            text(get_value($auth, 'device_id'))
        ));
        $mode = strtoupper(first_non_blank(array(
            text(get_value($body, 'mode')),
            text(get_value($body, 'source_mode')),
            'SINGLE'
        )));
        if ($mode === 'BATCH') {
            json_response(200, submit_voice_batch($db, $body));
        }
        json_response(200, submit_voice_single($db, $body));
    }

    if ($path === '/api/mobile/candidates/products') {
        require_method('GET');
        json_response(200, array(
            'ok' => true,
            'items' => ai_product_candidates($db, query_param('q'), 12)
        ));
    }

    if ($path === '/api/mobile/candidates/jobs') {
        require_method('GET');
        json_response(200, array(
            'ok' => true,
            'items' => ai_job_candidates($db, query_param('q'), 12)
        ));
    }

    if (count($segments) === 5 && $segments[0] === 'api' && $segments[1] === 'mobile' && $segments[2] === 'voice') {
        $itemId = intval($segments[3]);
        if ($itemId <= 0) {
            json_response(400, array('ok' => false, 'error' => 'Ervenytelen AI tetel azonosito'));
        }
        $body = read_json_body();
        $reviewer = first_non_blank(array(text(get_value($auth, 'sub')), 'mobile'));
        if ($segments[4] === 'approve') {
            require_method('POST');
            $ok = ai_approve(
                $db,
                $itemId,
                $reviewer,
                text(get_value($body, 'note')),
                nullable_int(get_value($body, 'review_termek_id')),
                nullable_int(get_value($body, 'review_munka_id')),
                nullable_float(get_value($body, 'review_qty')),
                text(get_value($body, 'review_unit'))
            );
            json_response($ok ? 200 : 400, array('ok' => $ok));
        }
        if ($segments[4] === 'reject') {
            require_method('POST');
            ai_reject($db, $itemId, $reviewer, text(get_value($body, 'note')));
            json_response(200, array('ok' => true));
        }
    }

    json_response(404, array('ok' => false, 'error' => 'Unknown route'));
} catch (Exception $ex) {
    json_response(500, array('ok' => false, 'error' => $ex->getMessage()));
}

function db()
{
    $db = @new mysqli(API_DB_HOST, API_DB_USER, API_DB_PASS, API_DB_NAME);
    if ($db->connect_errno) {
        throw new Exception('Adatbazis kapcsolat sikertelen.');
    }
    $db->set_charset('utf8mb4');
    return $db;
}

function ensure_schema($db)
{
    static $done = false;
    if ($done) {
        return;
    }
    query_or_throw($db, "CREATE TABLE IF NOT EXISTS ai_voice_batch (
        id INT AUTO_INCREMENT PRIMARY KEY,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        raw_text TEXT NOT NULL,
        movement_type VARCHAR(10) NOT NULL,
        project_hint VARCHAR(255) DEFAULT NULL,
        device_id VARCHAR(120) DEFAULT NULL,
        speech_alternatives TEXT DEFAULT NULL,
        speech_confidence DECIMAL(6,4) DEFAULT 0,
        extracted_project_phrase VARCHAR(255) DEFAULT NULL,
        extracted_note VARCHAR(500) DEFAULT NULL,
        ai_source VARCHAR(40) DEFAULT 'fallback',
        item_count INT NOT NULL DEFAULT 0,
        status VARCHAR(20) NOT NULL DEFAULT 'PROCESSING'
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    query_or_throw($db, "CREATE TABLE IF NOT EXISTS ai_voice_item (
        id INT AUTO_INCREMENT PRIMARY KEY,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        batch_id INT DEFAULT NULL,
        source_mode VARCHAR(20) DEFAULT 'SINGLE',
        source_sequence INT DEFAULT NULL,
        raw_text VARCHAR(500) NOT NULL,
        movement_type VARCHAR(10) NOT NULL,
        qty DECIMAL(12,3) NOT NULL DEFAULT 0,
        unit VARCHAR(20) DEFAULT 'db',
        project_hint VARCHAR(255) DEFAULT NULL,
        device_id VARCHAR(120) DEFAULT NULL,
        speech_alternatives TEXT DEFAULT NULL,
        speech_confidence DECIMAL(6,4) DEFAULT 0,
        parsed_query VARCHAR(300) DEFAULT NULL,
        extracted_product_phrase VARCHAR(255) DEFAULT NULL,
        extracted_project_phrase VARCHAR(255) DEFAULT NULL,
        extracted_note VARCHAR(500) DEFAULT NULL,
        ai_source VARCHAR(40) DEFAULT 'fallback',
        matched_termek_id INT DEFAULT NULL,
        matched_termek_nev VARCHAR(255) DEFAULT NULL,
        matched_munka_id INT DEFAULT NULL,
        matched_munkanev VARCHAR(255) DEFAULT NULL,
        product_confidence DECIMAL(6,4) DEFAULT 0,
        project_confidence DECIMAL(6,4) DEFAULT 0,
        confidence DECIMAL(6,4) DEFAULT 0,
        review_termek_id INT DEFAULT NULL,
        review_termek_nev VARCHAR(255) DEFAULT NULL,
        review_munka_id INT DEFAULT NULL,
        review_munkanev VARCHAR(255) DEFAULT NULL,
        review_qty DECIMAL(12,3) DEFAULT NULL,
        review_unit VARCHAR(20) DEFAULT NULL,
        status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
        review_note VARCHAR(500) DEFAULT NULL,
        reviewed_at DATETIME DEFAULT NULL,
        reviewed_by VARCHAR(80) DEFAULT NULL
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    query_or_throw($db, "CREATE TABLE IF NOT EXISTS ai_voice_conversation (
        id INT AUTO_INCREMENT PRIMARY KEY,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        created_by VARCHAR(120) NOT NULL,
        device_id VARCHAR(120) DEFAULT NULL,
        source_mode VARCHAR(30) NOT NULL DEFAULT 'PUSH_TO_TALK',
        status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
        movement_type VARCHAR(10) DEFAULT NULL,
        product_phrase VARCHAR(255) DEFAULT NULL,
        termek_id INT DEFAULT NULL,
        termek_name VARCHAR(255) DEFAULT NULL,
        qty DECIMAL(12,3) DEFAULT NULL,
        unit VARCHAR(20) DEFAULT NULL,
        project_phrase VARCHAR(255) DEFAULT NULL,
        munka_id INT DEFAULT NULL,
        munkanev VARCHAR(255) DEFAULT NULL,
        note VARCHAR(500) DEFAULT NULL,
        pending_field VARCHAR(40) DEFAULT NULL,
        assistant_text VARCHAR(1000) DEFAULT NULL,
        last_user_text VARCHAR(500) DEFAULT NULL,
        pending_product_choices_json TEXT DEFAULT NULL,
        pending_job_choices_json TEXT DEFAULT NULL,
        recorded_items_json TEXT DEFAULT NULL,
        created_voice_item_id INT DEFAULT NULL,
        KEY ix_ai_voice_conversation_status (status),
        KEY ix_ai_voice_conversation_user (created_by)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    query_or_throw($db, "CREATE TABLE IF NOT EXISTS ai_voice_conversation_turn (
        id INT AUTO_INCREMENT PRIMARY KEY,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        conversation_id INT NOT NULL,
        actor VARCHAR(20) NOT NULL,
        turn_index INT NOT NULL DEFAULT 1,
        text VARCHAR(1000) DEFAULT NULL,
        payload_json TEXT DEFAULT NULL,
        KEY ix_ai_voice_conversation_turn_conv (conversation_id),
        KEY ix_ai_voice_conversation_turn_actor (actor)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    query_or_throw($db, "CREATE TABLE IF NOT EXISTS ai_termek_alias (
        id INT AUTO_INCREMENT PRIMARY KEY,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        normalized_alias VARCHAR(255) NOT NULL,
        alias_text VARCHAR(255) NOT NULL,
        termek_id INT NOT NULL,
        hit_count INT NOT NULL DEFAULT 1,
        last_used_at DATETIME DEFAULT CURRENT_TIMESTAMP,
        last_source_text VARCHAR(500) DEFAULT NULL,
        UNIQUE KEY uq_ai_termek_alias (normalized_alias, termek_id),
        KEY ix_ai_termek_alias_termek (termek_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    query_or_throw($db, "CREATE TABLE IF NOT EXISTS ai_munka_alias (
        id INT AUTO_INCREMENT PRIMARY KEY,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
        normalized_alias VARCHAR(255) NOT NULL,
        alias_text VARCHAR(255) NOT NULL,
        munka_id INT NOT NULL,
        hit_count INT NOT NULL DEFAULT 1,
        last_used_at DATETIME DEFAULT CURRENT_TIMESTAMP,
        last_source_text VARCHAR(500) DEFAULT NULL,
        UNIQUE KEY uq_ai_munka_alias (normalized_alias, munka_id),
        KEY ix_ai_munka_alias_munka (munka_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    query_or_throw($db, "CREATE TABLE IF NOT EXISTS mobile_document_annotation (
        id INT AUTO_INCREMENT PRIMARY KEY,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        munka_id INT NOT NULL,
        document_id VARCHAR(190) NOT NULL,
        document_name VARCHAR(255) DEFAULT NULL,
        page_number INT DEFAULT NULL,
        anchor_x DECIMAL(10,4) DEFAULT NULL,
        anchor_y DECIMAL(10,4) DEFAULT NULL,
        note VARCHAR(1000) NOT NULL,
        created_by VARCHAR(120) NOT NULL,
        KEY ix_mobile_doc_ann_doc (document_id),
        KEY ix_mobile_doc_ann_job (munka_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    query_ignore($db, "CREATE INDEX ix_ai_voice_item_batch ON ai_voice_item (batch_id)");
    query_ignore($db, "ALTER TABLE ai_voice_conversation ADD COLUMN pending_product_choices_json TEXT DEFAULT NULL");
    query_ignore($db, "ALTER TABLE ai_voice_conversation ADD COLUMN pending_job_choices_json TEXT DEFAULT NULL");
    query_ignore($db, "ALTER TABLE ai_voice_conversation ADD COLUMN recorded_items_json TEXT DEFAULT NULL");
    query_ignore($db, "ALTER TABLE rajzok ADD COLUMN kep_szelesseg INT NOT NULL DEFAULT 0");
    query_ignore($db, "ALTER TABLE rajzok ADD COLUMN kep_magassag INT NOT NULL DEFAULT 0");
    query_ignore($db, "ALTER TABLE rajzok ADD COLUMN szemlelet_tipus VARCHAR(20) NOT NULL DEFAULT 'ALAPRAJZ'");
    query_ignore($db, "ALTER TABLE rajzok ADD COLUMN alaprajz_id INT DEFAULT NULL");
    query_ignore($db, "ALTER TABLE rajzok ADD COLUMN fal_elem_id INT DEFAULT NULL");
    query_ignore($db, "ALTER TABLE rajzok ADD COLUMN fal_magassag_cm DECIMAL(10,2) NOT NULL DEFAULT 0");
    query_ignore($db, "ALTER TABLE rajzok ADD COLUMN fal_hossz_cm DECIMAL(10,2) NOT NULL DEFAULT 0");
    query_ignore($db, "CREATE TABLE IF NOT EXISTS rajz_elem_kapcsolat ("
        . "id INT AUTO_INCREMENT PRIMARY KEY, "
        . "alaprajz_id INT NOT NULL, "
        . "fal_nezet_rajz_id INT NOT NULL, "
        . "fal_elem_id INT NOT NULL, "
        . "fal_nezet_elem_id INT NOT NULL, "
        . "pozicio_along_fal_cm DECIMAL(10,2) NOT NULL DEFAULT 0, "
        . "magassag_cm DECIMAL(10,2) NOT NULL DEFAULT 0, "
        . "magassag_padlo_cm DECIMAL(10,2) NOT NULL DEFAULT 0, "
        . "pozicio_oldal VARCHAR(4) DEFAULT 'BAL', "
        . "pozicio_perem_cm DECIMAL(10,2) NOT NULL DEFAULT 0, "
        . "meret_felirat VARCHAR(64) DEFAULT NULL, "
        . "fuggoleges_hossz_cm DECIMAL(10,2) DEFAULT NULL, "
        . "elem_tipus INT NOT NULL DEFAULT 0, "
        . "elem_nev VARCHAR(255) DEFAULT NULL, "
        . "UNIQUE KEY ux_kapcs_fal_nezet_elem (fal_nezet_elem_id), "
        . "KEY ix_kapcs_alaprajz (alaprajz_id), "
        . "KEY ix_kapcs_fal_elem (fal_elem_id)"
        . ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    query_ignore($db, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN pozicio_oldal VARCHAR(4) DEFAULT 'BAL'");
    query_ignore($db, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN pozicio_perem_cm DECIMAL(10,2) NOT NULL DEFAULT 0");
    query_ignore($db, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN magassag_padlo_cm DECIMAL(10,2) NOT NULL DEFAULT 0");
    query_ignore($db, "ALTER TABLE rajz_elem_kapcsolat ADD COLUMN meret_felirat VARCHAR(64) DEFAULT NULL");
    query_or_throw($db, "CREATE TABLE IF NOT EXISTS mobile_job_photo (
        id INT AUTO_INCREMENT PRIMARY KEY,
        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
        munka_id INT NOT NULL,
        file_name VARCHAR(255) NOT NULL,
        mime_type VARCHAR(64) NOT NULL DEFAULT 'image/jpeg',
        caption VARCHAR(2000) DEFAULT NULL,
        created_by VARCHAR(120) NOT NULL,
        KEY ix_mobile_job_photo_job (munka_id)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
    $done = true;
}

function mobile_find_employee($db, $name)
{
    $stmt = $db->prepare("SELECT id, Nev FROM alkalmazottak WHERE LOWER(Nev)=LOWER(?) LIMIT 1");
    if (!$stmt) {
        throw new Exception('Login előkészítési hiba.');
    }
    $clean = trim($name);
    $stmt->bind_param('s', $clean);
    $stmt->execute();
    $result = $stmt->get_result();
    $row = $result ? $result->fetch_assoc() : null;
    $stmt->close();
    if (!$row) {
        return null;
    }
    return array(
        'id' => intval($row['id']),
        'nev' => text($row['Nev'])
    );
}

function mobile_jobs($db, $query)
{
    $normalized = strtolower(trim($query));
    $like = '%' . $normalized . '%';
    $sql = "SELECT m.id, m.munkanev, m.munkacime, m.allapot, m.hozzaDatum, m.elkezdve, m.befejezve,
            m.bevetel, m.munkatav, m.pluszkm, m.mappa_nev, m.general AS general_id, g.nev AS general_nev,
            (SELECT COUNT(*) FROM dokumentumok d WHERE d.munka=m.id) AS dokumentum_db,
            (SELECT COUNT(*) FROM rajzok r WHERE r.munkaid=m.id) AS rajz_db
            FROM munkak m
            LEFT JOIN general_kivitelezok g ON g.id=m.general
            WHERE m.allapot IN ('1','2','3')
            AND (?='' OR LOWER(m.munkanev) LIKE ? OR LOWER(m.munkacime) LIKE ?)
            ORDER BY CASE WHEN m.allapot='2' THEN 0 WHEN m.allapot='1' THEN 1 ELSE 2 END, m.munkanev ASC";
    $stmt = $db->prepare($sql);
    if (!$stmt) {
        throw new Exception('Munkalista lekérdezési hiba.');
    }
    $stmt->bind_param('sss', $normalized, $like, $like);
    $stmt->execute();
    $rows = result_rows($stmt);
    $stmt->close();
    return map_int_keys($rows, array('id', 'general_id', 'dokumentum_db', 'rajz_db'));
}

function mobile_job_detail($db, $jobId)
{
    $sql = "SELECT m.id, m.munkanev, m.munkacime, m.allapot, m.hozzaDatum, m.elkezdve, m.befejezve,
            m.bevetel, m.munkatav, m.pluszkm, m.mappa_nev, m.epulet_nev, g.nev AS general_nev, g.mappa_nev AS general_mappa,
            (SELECT COUNT(*) FROM dokumentumok d WHERE d.munka=m.id) AS dokumentum_db,
            (SELECT COUNT(*) FROM rajzok r WHERE r.munkaid=m.id) AS rajz_db
            FROM munkak m
            LEFT JOIN general_kivitelezok g ON g.id=m.general
            WHERE m.id=? LIMIT 1";
    $stmt = $db->prepare($sql);
    if (!$stmt) {
        throw new Exception('Munka részlet lekérdezési hiba.');
    }
    $stmt->bind_param('i', $jobId);
    $stmt->execute();
    $rows = result_rows($stmt);
    $stmt->close();
    if (empty($rows)) {
        return null;
    }
    $job = $rows[0];
    $job['id'] = intval($job['id']);
    $job['dokumentum_db'] = intval($job['dokumentum_db']);
    $job['rajz_db'] = intval($job['rajz_db']);
    $job['drive_plans_folder'] = job_drive_plans_base_path($job);
    return $job;
}

function list_job_documents($db, $jobId)
{
    $job = mobile_job_detail($db, $jobId);
    if (!$job) {
        return array();
    }
    $lookup = document_type_lookup($db, $jobId);
    $rows = array();
    $roots = job_document_dirs($job);
    foreach ($roots as $root) {
        if (!is_dir($root)) {
            continue;
        }
        $iterator = new RecursiveIteratorIterator(
            new RecursiveDirectoryIterator($root, FilesystemIterator::SKIP_DOTS)
        );
        foreach ($iterator as $fileInfo) {
            if (!$fileInfo->isFile()) {
                continue;
            }
            $name = $fileInfo->getFilename();
            if (strtolower($name) === 'desktop.ini') {
                continue;
            }
            $relativePath = str_replace('\\', '/', substr($fileInfo->getPathname(), strlen($root) + 1));
            $key = strtolower($relativePath);
            $type = isset($lookup[$key]) ? $lookup[$key] : infer_document_type($name);
            $rows[] = array(
                'id' => encode_document_id($jobId, $relativePath),
                'munka_id' => intval($jobId),
                'name' => $name,
                'relative_path' => $relativePath,
                'drive_logical_path' => job_drive_logical_path($job, $relativePath),
                'document_type' => $type,
                'mime_type' => mime_type_for_file($fileInfo->getPathname()),
                'is_plan' => is_plan_file($name) || $type === 'Tervrajz',
                'size_bytes' => intval($fileInfo->getSize()),
                'modified_at' => gmdate('c', intval($fileInfo->getMTime()))
            );
        }
        if (!empty($rows)) {
            break;
        }
    }
    usort($rows, 'compare_documents');
    return $rows;
}

function list_job_plans($db, $job, $jobId)
{
    if (!$job || !is_array($job)) {
        return array();
    }
    // fajl_nev: aktuális séma (alaprajz oszlop nincs minden adatbázisban)
    $sql = "SELECT id, munkaid, fajl_nev, szemlelet_tipus, alaprajz_id, fal_elem_id FROM rajzok WHERE munkaid=? ORDER BY id ASC";
    $stmt = $db->prepare($sql);
    if (!$stmt) {
        return array();
    }
    $jobIdStr = strval(intval($jobId));
    $stmt->bind_param('s', $jobIdStr);
    if (!$stmt->execute()) {
        $stmt->close();
        return array();
    }
    $rows = result_rows($stmt);
    $stmt->close();
    $out = array();
    foreach ($rows as $row) {
        $fileName = trim(utf8_clean(text(get_value($row, 'fajl_nev'))));
        if ($fileName === '') {
            continue;
        }
        $drive = job_drive_logical_path($job, $fileName);
        $szerkName = mobile_plan_szerk_filename($fileName);
        $driveSzerk = $szerkName !== '' ? job_drive_logical_path($job, $szerkName) : '';
        $szemlelet = strtoupper(trim(text(get_value($row, 'szemlelet_tipus'))));
        if ($szemlelet === '') {
            $szemlelet = 'ALAPRAJZ';
        }
        if ($szemlelet === 'FALNEZET') {
            continue;
        }
        $out[] = array(
            'id' => intval($row['id']),
            'munka_id' => intval(get_value($row, 'munkaid')),
            'name' => $fileName,
            'drive_logical_path' => $drive,
            'drive_logical_path_szerk' => $driveSzerk,
            'mime_type' => mime_type_for_file($fileName),
            'szemlelet_tipus' => $szemlelet
        );
    }
    return $out;
}

function mobile_fal_elem_length_cm($x1, $y1, $x2, $y2, $marany)
{
    if ($marany <= 0) {
        return 0.0;
    }
    $dx = floatval($x2) - floatval($x1);
    $dy = floatval($y2) - floatval($y1);
    return sqrt($dx * $dx + $dy * $dy) * $marany;
}

function mobile_fal_height_cm_from_elem_row($elemRow)
{
    if (!$elemRow) {
        return 270.0;
    }
    $belm = floatval(get_value($elemRow, 'belmagassag'));
    if ($belm > 0) {
        return $belm;
    }
    return 270.0;
}

function mobile_resolve_fal_nezet($db, $alaprajzId, $falElemId)
{
    $stmt = $db->prepare(
        "SELECT id, fajl_nev, fal_hossz_cm, fal_magassag_cm FROM rajzok "
        . "WHERE alaprajz_id=? AND fal_elem_id=? AND UPPER(szemlelet_tipus)='FALNEZET' LIMIT 1"
    );
    if (!$stmt) {
        return null;
    }
    $stmt->bind_param('ii', $alaprajzId, $falElemId);
    if (!$stmt->execute()) {
        $stmt->close();
        return null;
    }
    $res = $stmt->get_result();
    $row = $res ? $res->fetch_assoc() : null;
    $stmt->close();
    if ($row) {
        return array(
            'fal_nezet_rajz_id' => intval($row['id']),
            'name' => utf8_clean(text(get_value($row, 'fajl_nev'))),
            'fal_hossz_cm' => floatval(get_value($row, 'fal_hossz_cm')),
            'fal_magassag_cm' => floatval(get_value($row, 'fal_magassag_cm')),
            'created' => false
        );
    }

    $stmtAlap = $db->prepare("SELECT marany, munkaid, tipus FROM rajzok WHERE id=? LIMIT 1");
    if (!$stmtAlap) {
        return null;
    }
    $stmtAlap->bind_param('i', $alaprajzId);
    if (!$stmtAlap->execute()) {
        $stmtAlap->close();
        return null;
    }
    $resAlap = $stmtAlap->get_result();
    $alapRow = $resAlap ? $resAlap->fetch_assoc() : null;
    $stmtAlap->close();
    if (!$alapRow) {
        return null;
    }
    $marany = floatval(get_value($alapRow, 'marany'));
    if ($marany <= 0) {
        return null;
    }

    $stmtElem = $db->prepare(
        "SELECT tipus, x1, y1, x2, y2, belmagassag FROM rajzelem WHERE id=? LIMIT 1"
    );
    if (!$stmtElem) {
        return null;
    }
    $stmtElem->bind_param('i', $falElemId);
    if (!$stmtElem->execute()) {
        $stmtElem->close();
        return null;
    }
    $resElem = $stmtElem->get_result();
    $elemRow = $resElem ? $resElem->fetch_assoc() : null;
    $stmtElem->close();
    if (!$elemRow) {
        return null;
    }
    if (!mobile_is_fali_szerelés_elem_row($elemRow)) {
        return null;
    }

    $falHosszCm = mobile_fal_elem_length_cm(
        get_value($elemRow, 'x1'),
        get_value($elemRow, 'y1'),
        get_value($elemRow, 'x2'),
        get_value($elemRow, 'y2'),
        $marany
    );
    $falMagassagCm = mobile_fal_height_cm_from_elem_row($elemRow);

    $sqlIns = "INSERT INTO rajzok(munkaid, tipus, fajl_nev, marany, nagyitas, beall_nagyitas, ikon_meret, "
        . "szemlelet_tipus, alaprajz_id, fal_elem_id, fal_hossz_cm, fal_magassag_cm) "
        . "SELECT munkaid, tipus, CONCAT('fal_', ?), marany, nagyitas, beall_nagyitas, ikon_meret, "
        . "'FALNEZET', ?, ?, ?, ? FROM rajzok WHERE id=? LIMIT 1";
    $stmtIns = $db->prepare($sqlIns);
    if (!$stmtIns) {
        return null;
    }
    $stmtIns->bind_param(
        'iiiddi',
        $falElemId,
        $alaprajzId,
        $falElemId,
        $falHosszCm,
        $falMagassagCm,
        $alaprajzId
    );
    if (!$stmtIns->execute()) {
        $stmtIns->close();
        return null;
    }
    $newId = intval($db->insert_id);
    $stmtIns->close();
    if ($newId <= 0) {
        return null;
    }
    return array(
        'fal_nezet_rajz_id' => $newId,
        'name' => 'fal_' . $falElemId,
        'fal_hossz_cm' => $falHosszCm,
        'fal_magassag_cm' => $falMagassagCm,
        'created' => true
    );
}

function utf8_clean($value)
{
    $text = text($value);
    if ($text === '') {
        return '';
    }
    if (function_exists('mb_convert_encoding')) {
        $converted = @mb_convert_encoding($text, 'UTF-8', 'UTF-8');
        return $converted !== false ? $converted : $text;
    }
    return $text;
}

/** Fal hossz cm alaprajz falvonalból (desktop RajzFalNezetService.wallLengthCm). */
function mobile_wall_length_cm_from_elem($wallRow, $marany)
{
    $x1 = intval(get_value($wallRow, 'x1'));
    $y1 = intval(get_value($wallRow, 'y1'));
    $x2 = intval(get_value($wallRow, 'x2'));
    $y2 = intval(get_value($wallRow, 'y2'));
    $dx = $x2 - $x1;
    $dy = $y2 - $y1;
    return hypot($dx, $dy) * max(0.001, floatval($marany));
}

/** Logikai pont a fal mentén (desktop wallPointAtCm, Oszto nélkül). */
function mobile_wall_point_at_cm($wallRow, $alongCm, $falHosszCm)
{
    $x1 = floatval(get_value($wallRow, 'x1'));
    $y1 = floatval(get_value($wallRow, 'y1'));
    $x2 = floatval(get_value($wallRow, 'x2'));
    $y2 = floatval(get_value($wallRow, 'y2'));
    $t = $falHosszCm > 0.0 ? max(0.0, min(1.0, $alongCm / $falHosszCm)) : 0.0;
    return array(
        'x' => $x1 + $t * ($x2 - $x1),
        'y' => $y1 + $t * ($y2 - $y1)
    );
}

function mobile_sync_marker_label($elemNev, $meretFelirat, $pozOldal, $peremCm, $padloCm, $fuggolegesCm)
{
    $nev = trim(strval($elemNev));
    $meret = trim(strval($meretFelirat));
    if ($meret === '') {
        $oldal = strtoupper(trim(strval($pozOldal)));
        if ($oldal !== 'JOBB') {
            $oldal = 'BAL';
        }
        $v = ($oldal === 'JOBB') ? 'J' : 'B';
        $meret = $v . strval(intval(round(floatval($peremCm)))) . ' · ' . strval(intval(round(floatval($padloCm))));
    }
    if ($fuggolegesCm > 0.0) {
        $meret .= ' ↑' . strval(intval(round($fuggolegesCm)));
    }
    if ($nev === '') {
        return $meret;
    }
    return $nev . ' · ' . $meret;
}

/** Eszköztár (desktop EszkozTar). */
function mobile_plan_tools($db)
{
    $out = array();
    $katRes = $db->query('SELECT nev FROM eszkozkategoriak ORDER BY pozicio ASC');
    if (!$katRes) {
        return $out;
    }
    while ($katRow = $katRes->fetch_assoc()) {
        $katNev = text(get_value($katRow, 'nev'));
        if ($katNev === '') {
            continue;
        }
        $stmt = $db->prepare('SELECT nev, tipus, ikon FROM eszkozok WHERE kategoria=? ORDER BY nev ASC');
        if (!$stmt) {
            continue;
        }
        $stmt->bind_param('s', $katNev);
        if (!$stmt->execute()) {
            $stmt->close();
            continue;
        }
        $res = $stmt->get_result();
        while ($row = $res->fetch_assoc()) {
            $nev = utf8_clean(text(get_value($row, 'nev')));
            if ($nev === '') {
                continue;
            }
            $out[] = array(
                'name' => $nev,
                'category' => utf8_clean($katNev),
                'tool_type' => utf8_clean(text(get_value($row, 'tipus'))),
                'icon_key' => utf8_clean(text(get_value($row, 'ikon')))
            );
        }
        $stmt->close();
    }
    return $out;
}

function mobile_is_fali_szerelés_elem_row($row)
{
    $tipus = intval(get_value($row, 'tipus'));
    if ($tipus !== 1 && $tipus !== 2) {
        return false;
    }
    $ertek = trim(text(get_value($row, 'ertek')));
    if (stripos($ertek, 'falmeta:') === 0) {
        return true;
    }
    $blob = mb_strtolower(
        trim(text(get_value($row, 'nev'))) . ' ' .
        trim(text(get_value($row, 'tipus_nev'))) . ' ' .
        $ertek
    );
    return strpos($blob, 'fali szerel') !== false;
}

function mobile_is_wall_line_elem_row($row)
{
    $tipus = intval(get_value($row, 'tipus'));
    return $tipus === 1 || $tipus === 2;
}

function mobile_plan_element_row_to_json($db, $row)
{
    $tipus = intval(get_value($row, 'tipus'));
    $nev = utf8_clean(text(get_value($row, 'nev')));
    $ertek = utf8_clean(text(get_value($row, 'ertek')));
    $tipusNev = ($tipus === 33) ? $nev : $ertek;
    $iconIkon = '';
    $iconUrl = '';
    $iconPngBase64 = '';
    if ($tipus === 4) {
        $iconIkon = mobile_resolve_icon_key($db, $ertek, $nev);
        if ($iconIkon !== '') {
            $iconUrl = mobile_public_icon_url($iconIkon);
            $iconPngBase64 = mobile_read_icon_base64($iconIkon);
        }
    }
    return array(
        'id' => intval(get_value($row, 'id')),
        'tipus' => $tipus,
        'nev' => $nev,
        'tipus_nev' => $tipusNev,
        'ertek' => $ertek,
        'icon_ikon' => $iconIkon,
        'icon_url' => $iconUrl,
        'icon_png_base64' => $iconPngBase64,
        'x1' => intval(get_value($row, 'x1')),
        'y1' => intval(get_value($row, 'y1')),
        'x2' => intval(get_value($row, 'x2')),
        'y2' => intval(get_value($row, 'y2')),
        'mappa' => intval(get_value($row, 'mappa')),
        'belmagassag' => floatval(get_value($row, 'belmagassag')),
        'szin' => text(get_value($row, 'szin')),
        'megjelenit' => intval(get_value($row, 'megjelenit')) !== 0
    );
}

function mobile_plan_element_fetch($db, $elemId)
{
    $stmt = $db->prepare(
        'SELECT id, rajzid, tipus, nev, ertek, x1, y1, x2, y2, mappa, belmagassag, szin, megjelenit FROM rajzelem WHERE id=? LIMIT 1'
    );
    if (!$stmt) {
        return null;
    }
    $stmt->bind_param('i', $elemId);
    if (!$stmt->execute()) {
        $stmt->close();
        return null;
    }
    $res = $stmt->get_result();
    $row = $res ? $res->fetch_assoc() : null;
    $stmt->close();
    return $row;
}

function mobile_is_szinkronizalhato_tipus($tipus)
{
    return in_array(intval($tipus), array(1, 2, 3, 4, 5, 6), true);
}

function mobile_cm_from_log($logPx, $marany)
{
    if ($marany <= 0.0) {
        return 0.0;
    }
    return max(0.0, floatval($logPx) * floatval($marany));
}

function mobile_format_meret_felirat($oldal, $peremCm, $padloCm)
{
    $v = (strtoupper($oldal) === 'JOBB') ? 'J' : 'B';
    return $v . strval(intval(round($peremCm))) . ' · ' . strval(intval(round($padloCm)));
}

/** Desktop FalMeretSzamitas – falnézet elem → CAD méret. */
function mobile_compute_fal_meret($tipus, $x1, $y1, $x2, $y2, $falHosszCm, $falMagassagCm, $marany)
{
    if ($marany <= 0.0 || $falHosszCm <= 0.0 || $falMagassagCm <= 0.0) {
        return null;
    }
    $tipus = intval($tipus);
    $x1 = floatval($x1);
    $y1 = floatval($y1);
    $x2 = floatval($x2);
    $y2 = floatval($y2);
    if ($tipus === 4) {
        $ew = $x2 > 0 ? $x2 : 25.0;
        $jobbX = $x1 + max(0.0, $ew);
        $balCm = mobile_cm_from_log($x1, $marany);
        $jobbCm = max(0.0, $falHosszCm - mobile_cm_from_log($jobbX, $marany));
        $padloCm = max(0.0, mobile_cm_from_log($y1, $marany));
    } else {
        $cx = ($x1 + $x2) / 2.0;
        $cy = ($tipus === 4) ? ($y1 + $y2 / 2.0) : (($y1 + $y2) / 2.0);
        $balCm = mobile_cm_from_log($cx, $marany);
        $jobbCm = max(0.0, $falHosszCm - $balCm);
        $padloCm = max(0.0, mobile_cm_from_log($cy, $marany));
    }
    if ($balCm <= $jobbCm) {
        $oldal = 'BAL';
        $peremCm = $balCm;
    } else {
        $oldal = 'JOBB';
        $peremCm = $jobbCm;
    }
    return array(
        'pozicio_oldal' => $oldal,
        'pozicio_perem_cm' => $peremCm,
        'magassag_padlo_cm' => $padloCm,
        'pozicio_along_fal_cm' => $balCm,
        'meret_felirat' => mobile_format_meret_felirat($oldal, $peremCm, $padloCm)
    );
}

function mobile_compute_fuggoleges_cm($row, $marany)
{
    $tipus = intval(get_value($row, 'tipus'));
    if ($tipus === 2) {
        $x1 = floatval(get_value($row, 'x1'));
        $y1 = floatval(get_value($row, 'y1'));
        $x2 = floatval(get_value($row, 'x2'));
        $y2 = floatval(get_value($row, 'y2'));
        if (abs($y2 - $y1) >= abs($x2 - $x1)) {
            return mobile_cm_from_log(hypot($x2 - $x1, $y2 - $y1), $marany);
        }
        return null;
    }
    if ($tipus === 4) {
        $belm = floatval(get_value($row, 'belmagassag'));
        if ($belm > 0.0) {
            return $belm;
        }
    }
    return null;
}

function mobile_fal_nezet_kontext($db, $falNezetRajzId)
{
    $stmt = $db->prepare(
        'SELECT szemlelet_tipus, alaprajz_id, fal_elem_id, marany, fal_hossz_cm, fal_magassag_cm '
        . 'FROM rajzok WHERE id=? LIMIT 1'
    );
    if (!$stmt) {
        return null;
    }
    $stmt->bind_param('i', $falNezetRajzId);
    if (!$stmt->execute()) {
        $stmt->close();
        return null;
    }
    $res = $stmt->get_result();
    $row = $res ? $res->fetch_assoc() : null;
    $stmt->close();
    if (!$row) {
        return null;
    }
    $szem = strtoupper(trim(text(get_value($row, 'szemlelet_tipus'))));
    if ($szem !== 'FALNEZET') {
        return null;
    }
    $alaprajzId = intval(get_value($row, 'alaprajz_id'));
    $falElemId = intval(get_value($row, 'fal_elem_id'));
    if ($alaprajzId <= 0 || $falElemId <= 0) {
        return null;
    }
    return array(
        'alaprajz_id' => $alaprajzId,
        'fal_elem_id' => $falElemId,
        'marany' => max(0.001, floatval(get_value($row, 'marany'))),
        'fal_hossz_cm' => max(0.0, floatval(get_value($row, 'fal_hossz_cm'))),
        'fal_magassag_cm' => max(0.0, floatval(get_value($row, 'fal_magassag_cm')))
    );
}

function mobile_parse_falmeta_labels($ertek)
{
    $left = 'BAL';
    $right = 'JOBB';
    if (strpos($ertek, 'falmeta:') === 0) {
        if (preg_match('/left=([^;]+)/i', $ertek, $mL)) {
            $left = strtoupper(trim($mL[1]));
        }
        if (preg_match('/right=([^;]+)/i', $ertek, $mR)) {
            $right = strtoupper(trim($mR[1]));
        }
    }
    return array('left_label' => $left, 'right_label' => $right);
}

function mobile_sync_kapcsolat_from_fal_elem($db, $falNezetRajzId, $elemId)
{
    $ctx = mobile_fal_nezet_kontext($db, $falNezetRajzId);
    if (!$ctx) {
        return false;
    }
    $row = mobile_plan_element_fetch($db, $elemId);
    if (!$row || intval(get_value($row, 'rajzid')) !== intval($falNezetRajzId)) {
        return false;
    }
    if (!mobile_is_szinkronizalhato_tipus(get_value($row, 'tipus'))) {
        return false;
    }
    $meret = mobile_compute_fal_meret(
        get_value($row, 'tipus'),
        get_value($row, 'x1'),
        get_value($row, 'y1'),
        get_value($row, 'x2'),
        get_value($row, 'y2'),
        $ctx['fal_hossz_cm'],
        $ctx['fal_magassag_cm'],
        $ctx['marany']
    );
    if ($meret === null) {
        return false;
    }
    $fug = mobile_compute_fuggoleges_cm($row, $ctx['marany']);
    $nev = utf8_clean(text(get_value($row, 'nev')));
    $tipus = intval(get_value($row, 'tipus'));
    $sql = 'INSERT INTO rajz_elem_kapcsolat (alaprajz_id, fal_nezet_rajz_id, fal_elem_id, fal_nezet_elem_id, '
        . 'pozicio_along_fal_cm, magassag_cm, magassag_padlo_cm, pozicio_oldal, pozicio_perem_cm, '
        . 'fuggoleges_hossz_cm, elem_tipus, elem_nev, meret_felirat) '
        . 'VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) '
        . 'ON DUPLICATE KEY UPDATE alaprajz_id=VALUES(alaprajz_id), fal_nezet_rajz_id=VALUES(fal_nezet_rajz_id), '
        . 'fal_elem_id=VALUES(fal_elem_id), pozicio_along_fal_cm=VALUES(pozicio_along_fal_cm), '
        . 'magassag_cm=VALUES(magassag_cm), magassag_padlo_cm=VALUES(magassag_padlo_cm), '
        . 'pozicio_oldal=VALUES(pozicio_oldal), pozicio_perem_cm=VALUES(pozicio_perem_cm), '
        . 'fuggoleges_hossz_cm=VALUES(fuggoleges_hossz_cm), elem_tipus=VALUES(elem_tipus), '
        . 'elem_nev=VALUES(elem_nev), meret_felirat=VALUES(meret_felirat)';
    $stmt = $db->prepare($sql);
    if (!$stmt) {
        return false;
    }
    $along = floatval($meret['pozicio_along_fal_cm']);
    $padlo = floatval($meret['magassag_padlo_cm']);
    $oldal = text($meret['pozicio_oldal']);
    if ($oldal === '') {
        $oldal = 'BAL';
    }
    $perem = floatval($meret['pozicio_perem_cm']);
    $felirat = text($meret['meret_felirat']);
    $fugVal = $fug === null ? null : floatval($fug);
    $stmt->bind_param(
        'iiiidddsddiss',
        $ctx['alaprajz_id'],
        $falNezetRajzId,
        $ctx['fal_elem_id'],
        $elemId,
        $along,
        $padlo,
        $padlo,
        $oldal,
        $perem,
        $fugVal,
        $tipus,
        $nev,
        $felirat
    );
    $ok = $stmt->execute();
    $stmt->close();
    return $ok;
}

function mobile_delete_kapcsolat_by_fal_elem($db, $elemId)
{
    $stmt = $db->prepare('DELETE FROM rajz_elem_kapcsolat WHERE fal_nezet_elem_id=?');
    if (!$stmt) {
        return;
    }
    $stmt->bind_param('i', $elemId);
    $stmt->execute();
    $stmt->close();
}

function mobile_plan_element_create($db, $rajzId, $body)
{
    $tipus = intval(get_value($body, 'tipus'));
    if ($tipus <= 0) {
        return null;
    }
    $nev = utf8_clean(text(get_value($body, 'nev')));
    $ertek = utf8_clean(text(get_value($body, 'ertek')));
    $tipusNev = utf8_clean(text(get_value($body, 'tipus_nev')));
    if ($tipusNev === '') {
        $tipusNev = $nev;
    }
    $x1 = intval(get_value($body, 'x1'));
    $y1 = intval(get_value($body, 'y1'));
    $x2 = intval(get_value($body, 'x2'));
    $y2 = intval(get_value($body, 'y2'));
    $mappa = intval(get_value($body, 'mappa'));
    $belm = floatval(get_value($body, 'belmagassag'));
    $szin = text(get_value($body, 'szin'));
    if ($szin === '') {
        $szin = '0,0,0';
    }
    if ($tipus === 2 && mobile_name_looks_fali_szerelés($nev, $tipusNev) && strpos($ertek, 'falmeta:') !== 0) {
        $ertek = 'falmeta:left=BAL;right=JOBB;mirrored=0';
    }
    if ($tipus === 30 && $ertek === '') {
        $ertek = 'segedvonal';
        if ($nev === '') {
            $nev = 'segédvonal';
        }
    }
    $stmt = $db->prepare(
        'INSERT INTO rajzelem(rajzid, tipus, nev, ertek, x1, y1, x2, y2, mappa, belmagassag, szin, megjelenit) '
        . 'VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)'
    );
    if (!$stmt) {
        return null;
    }
    $rid = strval(intval($rajzId));
    $tipusStr = strval($tipus);
    if ($tipus === 4 && $ertek === '' && $tipusNev !== '') {
        $ertek = $tipusNev;
    }
    $stmt->bind_param(
        'ssssiiiiids',
        $rid,
        $tipusStr,
        $nev,
        $ertek,
        $x1,
        $y1,
        $x2,
        $y2,
        $mappa,
        $belm,
        $szin
    );
    if (!$stmt->execute()) {
        $stmt->close();
        return null;
    }
    $newId = intval($db->insert_id);
    $stmt->close();
    if ($newId <= 0) {
        return null;
    }
    $row = mobile_plan_element_fetch($db, $newId);
    if ($row) {
        mobile_sync_kapcsolat_from_fal_elem($db, $rajzId, $newId);
    }
    return $row ? mobile_plan_element_row_to_json($db, $row) : null;
}

function mobile_name_looks_fali_szerelés($nev, $tipusNev)
{
    $blob = mb_strtolower(trim($nev) . ' ' . trim($tipusNev));
    return strpos($blob, 'fali szerel') !== false;
}

function mobile_plan_element_update($db, $rajzId, $elemId, $body)
{
    $row = mobile_plan_element_fetch($db, $elemId);
    if (!$row || intval(get_value($row, 'rajzid')) !== intval($rajzId)) {
        return null;
    }
    $fields = array();
    $types = '';
    $vals = array();
    $map = array(
        'x1' => 'i', 'y1' => 'i', 'x2' => 'i', 'y2' => 'i',
        'mappa' => 'i', 'belmagassag' => 'd', 'szin' => 's', 'nev' => 's', 'ertek' => 's', 'megjelenit' => 'i'
    );
    foreach ($map as $col => $t) {
        if (!array_key_exists($col, $body) && !isset($body[$col])) {
            continue;
        }
        $fields[] = $col . '=?';
        $types .= $t;
        if ($t === 'i') {
            $vals[] = intval(get_value($body, $col));
        } elseif ($t === 'd') {
            $vals[] = floatval(get_value($body, $col));
        } else {
            $vals[] = text(get_value($body, $col));
        }
    }
    if (empty($fields)) {
        return mobile_plan_element_row_to_json($db, $row);
    }
    $sql = 'UPDATE rajzelem SET ' . implode(', ', $fields) . ' WHERE id=? AND rajzid=?';
    $stmt = $db->prepare($sql);
    if (!$stmt) {
        return null;
    }
    $types .= 'ii';
    $vals[] = $elemId;
    $vals[] = intval($rajzId);
    $stmt->bind_param($types, ...$vals);
    if (!$stmt->execute()) {
        $stmt->close();
        return null;
    }
    $stmt->close();
    $fresh = mobile_plan_element_fetch($db, $elemId);
    if ($fresh) {
        mobile_sync_kapcsolat_from_fal_elem($db, $rajzId, $elemId);
    }
    return $fresh ? mobile_plan_element_row_to_json($db, $fresh) : null;
}

function mobile_plan_element_delete($db, $rajzId, $elemId)
{
    mobile_delete_kapcsolat_by_fal_elem($db, $elemId);
    $stmt = $db->prepare('DELETE FROM rajzelem WHERE id=? AND rajzid=?');
    if (!$stmt) {
        return false;
    }
    $stmt->bind_param('ii', $elemId, $rajzId);
    $ok = $stmt->execute() && $stmt->affected_rows > 0;
    $stmt->close();
    return $ok;
}

function mobile_mirror_fal_wall($db, $alaprajzId, $falElemId, $alsoFalNezet)
{
    $row = mobile_plan_element_fetch($db, $falElemId);
    if (!$row || !mobile_is_fali_szerelés_elem_row($row)) {
        return null;
    }
    $x1 = intval(get_value($row, 'x2'));
    $y1 = intval(get_value($row, 'y2'));
    $x2 = intval(get_value($row, 'x1'));
    $y2 = intval(get_value($row, 'y1'));
    $ertek = text(get_value($row, 'ertek'));
    if (strpos($ertek, 'falmeta:') === 0) {
        if (preg_match('/left=([^;]+)/i', $ertek, $mL) && preg_match('/right=([^;]+)/i', $ertek, $mR)) {
            $left = trim($mL[1]);
            $right = trim($mR[1]);
            $mir = (strpos($ertek, 'mirrored=1') !== false) ? 0 : 1;
            $ertek = 'falmeta:left=' . $right . ';right=' . $left . ';mirrored=' . $mir;
        }
    }
    $stmt = $db->prepare('UPDATE rajzelem SET x1=?, y1=?, x2=?, y2=?, ertek=? WHERE id=?');
    if (!$stmt) {
        return null;
    }
    $stmt->bind_param('iiiisi', $x1, $y1, $x2, $y2, $ertek, $falElemId);
    if (!$stmt->execute()) {
        $stmt->close();
        return null;
    }
    $stmt->close();
    if ($alsoFalNezet) {
        $stmtFn = $db->prepare(
            "SELECT id FROM rajzok WHERE alaprajz_id=? AND fal_elem_id=? AND UPPER(szemlelet_tipus)='FALNEZET' LIMIT 1"
        );
        if ($stmtFn) {
            $stmtFn->bind_param('ii', $alaprajzId, $falElemId);
            if ($stmtFn->execute()) {
                $resFn = $stmtFn->get_result();
                $fnRow = $resFn ? $resFn->fetch_assoc() : null;
                $stmtFn->close();
                if ($fnRow) {
                    $fnRajzId = intval(get_value($fnRow, 'id'));
                    $stmtK = $db->prepare(
                        "UPDATE rajz_elem_kapcsolat SET pozicio_oldal=IF(UPPER(pozicio_oldal)='JOBB','BAL','JOBB') "
                        . "WHERE alaprajz_id=? AND fal_nezet_rajz_id=?"
                    );
                    if ($stmtK) {
                        $stmtK->bind_param('ii', $alaprajzId, $fnRajzId);
                        $stmtK->execute();
                        $stmtK->close();
                    }
                    $marany = 1.0;
                    $stmtM = $db->prepare('SELECT marany, fal_hossz_cm FROM rajzok WHERE id=? LIMIT 1');
                    if ($stmtM) {
                        $stmtM->bind_param('i', $alaprajzId);
                        if ($stmtM->execute()) {
                            $rM = $stmtM->get_result()->fetch_assoc();
                            if ($rM) {
                                $marany = floatval(get_value($rM, 'marany'));
                            }
                        }
                        $stmtM->close();
                    }
                    $vlw = $marany > 0 ? max(1, intval(round(floatval(get_value($row, 'fal_hossz_cm')) / $marany))) : 1;
                    if ($vlw <= 1) {
                        $freshWall = mobile_plan_element_fetch($db, $falElemId);
                        $falH = mobile_wall_length_cm_from_elem($freshWall, $marany > 0 ? $marany : 1.0);
                        $vlw = $marany > 0 ? max(1, intval(round($falH / $marany))) : 1;
                    }
                    $stmtE = $db->prepare('SELECT id, tipus, x1, y1, x2, y2 FROM rajzelem WHERE rajzid=?');
                    if ($stmtE) {
                        $stmtE->bind_param('i', $fnRajzId);
                        if ($stmtE->execute()) {
                            $resE = $stmtE->get_result();
                            while ($er = $resE->fetch_assoc()) {
                                $eid = intval(get_value($er, 'id'));
                                $tip = intval(get_value($er, 'tipus'));
                                if ($tip === 4) {
                                    $nw = max(1, intval(get_value($er, 'x2')));
                                    $nx = max(0, $vlw - intval(get_value($er, 'x1')) - $nw);
                                    $stmtU = $db->prepare('UPDATE rajzelem SET x1=? WHERE id=?');
                                    if ($stmtU) {
                                        $stmtU->bind_param('ii', $nx, $eid);
                                        $stmtU->execute();
                                        $stmtU->close();
                                    }
                                } elseif ($tip === 1 || $tip === 2) {
                                    $nx1 = $vlw - intval(get_value($er, 'x2'));
                                    $nx2 = $vlw - intval(get_value($er, 'x1'));
                                    $stmtU = $db->prepare('UPDATE rajzelem SET x1=?, x2=? WHERE id=?');
                                    if ($stmtU) {
                                        $stmtU->bind_param('iii', $nx1, $nx2, $eid);
                                        $stmtU->execute();
                                        $stmtU->close();
                                    }
                                }
                            }
                        }
                        $stmtE->close();
                    }
                }
            }
        }
    }
    $fresh = mobile_plan_element_fetch($db, $falElemId);
    return $fresh ? mobile_plan_element_row_to_json($db, $fresh) : null;
}

function mobile_sync_marker_icon_payload($db, $ertek, $nev)
{
    $iconIkon = mobile_resolve_icon_key($db, $ertek, $nev);
    $iconUrl = '';
    $iconPng = '';
    if ($iconIkon !== '') {
        $iconUrl = mobile_public_icon_url($iconIkon);
        $iconPng = mobile_read_icon_base64($iconIkon);
    }
    if ($iconPng === '') {
        foreach (array($iconIkon, '101') as $tryKey) {
            if ($tryKey === '') {
                continue;
            }
            $iconPng = mobile_read_icon_base64($tryKey);
            if ($iconPng !== '') {
                if ($iconIkon === '') {
                    $iconIkon = $tryKey;
                    $iconUrl = mobile_public_icon_url($tryKey);
                }
                break;
            }
        }
    }
    if ($iconPng === '') {
        $iconPng = mobile_default_icon_png_base64();
        if ($iconIkon === '') {
            $iconIkon = '101';
            $iconUrl = mobile_public_icon_url('101');
        }
    }
    return array(
        'icon_ikon' => $iconIkon,
        'icon_url' => $iconUrl,
        'icon_png_base64' => $iconPng
    );
}

/** Alaprajz: falnézetből szinkron jelölők (logikai x/y). */
function mobile_plan_sync_markers($db, $alaprajzId, $elemRows, $marany)
{
    $markers = array();
    $seenFalNezetElemIds = array();
    if ($alaprajzId <= 0) {
        return $markers;
    }
    $walls = array();
    foreach ($elemRows as $er) {
        $tid = intval(get_value($er, 'id'));
        if ($tid > 0 && mobile_is_wall_line_elem_row($er)) {
            $walls[$tid] = $er;
        }
    }
    $sql = "SELECT k.fal_elem_id, k.fal_nezet_elem_id, k.pozicio_along_fal_cm, k.meret_felirat, k.pozicio_oldal, "
        . "k.pozicio_perem_cm, k.magassag_padlo_cm, k.magassag_cm, k.fuggoleges_hossz_cm, k.elem_nev, k.elem_tipus, "
        . "fe.tipus AS fn_tipus, fe.ertek AS fn_ertek, fe.nev AS fn_nev, "
        . "r.fal_hossz_cm AS fal_hossz_cm "
        . "FROM rajz_elem_kapcsolat k "
        . "LEFT JOIN rajzok r ON r.id = k.fal_nezet_rajz_id "
        . "LEFT JOIN rajzelem fe ON fe.id = k.fal_nezet_elem_id "
        . "WHERE k.alaprajz_id=?";
    $stmt = $db->prepare($sql);
    if (!$stmt) {
        return $markers;
    }
    $stmt->bind_param('i', $alaprajzId);
    if (!$stmt->execute()) {
        $stmt->close();
        return $markers;
    }
    $rows = result_rows($stmt);
    $stmt->close();
    foreach ($rows as $row) {
        $falElemId = intval(get_value($row, 'fal_elem_id'));
        if ($falElemId <= 0 || !isset($walls[$falElemId])) {
            continue;
        }
        $falNezetElemId = intval(get_value($row, 'fal_nezet_elem_id'));
        if ($falNezetElemId > 0) {
            $seenFalNezetElemIds[$falNezetElemId] = true;
        }
        $wall = $walls[$falElemId];
        $alongCm = floatval(get_value($row, 'pozicio_along_fal_cm'));
        $falHosszCm = floatval(get_value($row, 'fal_hossz_cm'));
        if ($falHosszCm <= 0.0) {
            $falHosszCm = mobile_wall_length_cm_from_elem($wall, $marany);
        }
        $pt = mobile_wall_point_at_cm($wall, $alongCm, $falHosszCm);
        $padloCm = floatval(get_value($row, 'magassag_padlo_cm'));
        if ($padloCm <= 0.0) {
            $padloCm = floatval(get_value($row, 'magassag_cm'));
        }
        $label = mobile_sync_marker_label(
            get_value($row, 'elem_nev'),
            get_value($row, 'meret_felirat'),
            get_value($row, 'pozicio_oldal'),
            get_value($row, 'pozicio_perem_cm'),
            $padloCm,
            floatval(get_value($row, 'fuggoleges_hossz_cm'))
        );
        $elemTipus = intval(get_value($row, 'elem_tipus'));
        $fnTipus = intval(get_value($row, 'fn_tipus'));
        if ($elemTipus <= 0 && $fnTipus > 0) {
            $elemTipus = $fnTipus;
        }
        $iconIkon = '';
        $iconUrl = '';
        $iconPng = '';
        if ($elemTipus === 4) {
            $iconFields = mobile_sync_marker_icon_payload(
                $db,
                get_value($row, 'fn_ertek'),
                get_value($row, 'fn_nev')
            );
            $iconIkon = $iconFields['icon_ikon'];
            $iconUrl = $iconFields['icon_url'];
            $iconPng = $iconFields['icon_png_base64'];
        }
        $markers[] = array(
            'fal_elem_id' => $falElemId,
            'fal_nezet_elem_id' => $falNezetElemId,
            'x' => round($pt['x'], 2),
            'y' => round($pt['y'], 2),
            'label' => utf8_clean($label),
            'elem_nev' => utf8_clean(text(get_value($row, 'elem_nev'))),
            'meret_felirat' => utf8_clean(text(get_value($row, 'meret_felirat'))),
            'elem_tipus' => $elemTipus,
            'icon_ikon' => $iconIkon,
            'icon_url' => $iconUrl,
            'icon_png_base64' => $iconPng,
            'pozicio_oldal' => utf8_clean(text(get_value($row, 'pozicio_oldal')))
        );
    }
    $sqlFallback = "SELECT r.fal_elem_id, r.fal_hossz_cm, r.fal_magassag_cm, r.marany AS fal_marany, "
        . "fe.id AS fal_nezet_elem_id, fe.tipus AS tipus, fe.nev AS elem_nev, fe.ertek AS fn_ertek, "
        . "fe.x1, fe.y1, fe.x2, fe.y2, fe.belmagassag "
        . "FROM rajzok r "
        . "JOIN rajzelem fe ON fe.rajzid = r.id "
        . "WHERE r.alaprajz_id=? AND UPPER(r.szemlelet_tipus)='FALNEZET'";
    $stmtFallback = $db->prepare($sqlFallback);
    if ($stmtFallback) {
        $stmtFallback->bind_param('i', $alaprajzId);
        if ($stmtFallback->execute()) {
            $fallbackRows = result_rows($stmtFallback);
            foreach ($fallbackRows as $row) {
                $falNezetElemId = intval(get_value($row, 'fal_nezet_elem_id'));
                if ($falNezetElemId <= 0 || isset($seenFalNezetElemIds[$falNezetElemId])) {
                    continue;
                }
                $elemTipus = intval(get_value($row, 'tipus'));
                if (!mobile_is_szinkronizalhato_tipus($elemTipus)) {
                    continue;
                }
                $falElemId = intval(get_value($row, 'fal_elem_id'));
                if ($falElemId <= 0 || !isset($walls[$falElemId])) {
                    continue;
                }
                $falNezetMarany = floatval(get_value($row, 'fal_marany'));
                if ($falNezetMarany <= 0.0) {
                    $falNezetMarany = $marany > 0 ? $marany : 1.0;
                }
                $falHosszCm = floatval(get_value($row, 'fal_hossz_cm'));
                if ($falHosszCm <= 0.0) {
                    $falHosszCm = mobile_wall_length_cm_from_elem($walls[$falElemId], $marany > 0 ? $marany : 1.0);
                }
                $falMagassagCm = floatval(get_value($row, 'fal_magassag_cm'));
                if ($falMagassagCm <= 0.0) {
                    $falMagassagCm = 270.0;
                }
                $meret = mobile_compute_fal_meret(
                    $elemTipus,
                    get_value($row, 'x1'),
                    get_value($row, 'y1'),
                    get_value($row, 'x2'),
                    get_value($row, 'y2'),
                    $falHosszCm,
                    $falMagassagCm,
                    $falNezetMarany
                );
                if ($meret === null) {
                    continue;
                }
                $pt = mobile_wall_point_at_cm($walls[$falElemId], floatval($meret['pozicio_along_fal_cm']), $falHosszCm);
                $fuggoleges = mobile_compute_fuggoleges_cm($row, $falNezetMarany);
                $label = mobile_sync_marker_label(
                    get_value($row, 'elem_nev'),
                    $meret['meret_felirat'],
                    $meret['pozicio_oldal'],
                    $meret['pozicio_perem_cm'],
                    $meret['magassag_padlo_cm'],
                    $fuggoleges === null ? 0.0 : floatval($fuggoleges)
                );
                $iconIkon = '';
                $iconUrl = '';
                $iconPng = '';
                if ($elemTipus === 4) {
                    $iconFields = mobile_sync_marker_icon_payload(
                        $db,
                        get_value($row, 'fn_ertek'),
                        get_value($row, 'elem_nev')
                    );
                    $iconIkon = $iconFields['icon_ikon'];
                    $iconUrl = $iconFields['icon_url'];
                    $iconPng = $iconFields['icon_png_base64'];
                }
                $markers[] = array(
                    'fal_elem_id' => $falElemId,
                    'fal_nezet_elem_id' => $falNezetElemId,
                    'x' => round($pt['x'], 2),
                    'y' => round($pt['y'], 2),
                    'label' => utf8_clean($label),
                    'elem_nev' => utf8_clean(text(get_value($row, 'elem_nev'))),
                    'meret_felirat' => utf8_clean(text($meret['meret_felirat'])),
                    'elem_tipus' => $elemTipus,
                    'icon_ikon' => $iconIkon,
                    'icon_url' => $iconUrl,
                    'icon_png_base64' => $iconPng,
                    'pozicio_oldal' => utf8_clean(text($meret['pozicio_oldal']))
                );
                $seenFalNezetElemIds[$falNezetElemId] = true;
            }
        }
        $stmtFallback->close();
    }
    return $markers;
}

function mobile_plan_elements($db, $rajzId)
{
    $empty = array(
        'items' => array(),
        'coord_ref_width' => 0,
        'coord_ref_height' => 0
    );
    $stmt = $db->prepare("SELECT id FROM rajzok WHERE id=? LIMIT 1");
    if (!$stmt) {
        return $empty;
    }
    $stmt->bind_param('i', $rajzId);
    $stmt->execute();
    $res = $stmt->get_result();
    $exists = $res && $res->fetch_assoc();
    $stmt->close();
    if (!$exists) {
        return $empty;
    }
    $ikonMeret = 25;
    $planImageWidth = 0;
    $planImageHeight = 0;
    $szemlelet = 'ALAPRAJZ';
    $marany = 0.0;
    $falHosszCm = 0.0;
    $falMagassagCm = 0.0;
    $alaprajzIdOut = 0;
    $falElemIdOut = 0;
    $stmtMeret = $db->prepare(
        'SELECT ikon_meret, kep_szelesseg, kep_magassag, marany, szemlelet_tipus, alaprajz_id, fal_elem_id, '
        . 'fal_hossz_cm, fal_magassag_cm FROM rajzok WHERE id=? LIMIT 1'
    );
    if ($stmtMeret) {
        $stmtMeret->bind_param('i', $rajzId);
        if ($stmtMeret->execute()) {
            $resMeret = $stmtMeret->get_result();
            $rowMeret = $resMeret ? $resMeret->fetch_assoc() : null;
            if ($rowMeret) {
                $ikonMeret = max(8, intval(get_value($rowMeret, 'ikon_meret')));
                $planImageWidth = max(0, intval(get_value($rowMeret, 'kep_szelesseg')));
                $planImageHeight = max(0, intval(get_value($rowMeret, 'kep_magassag')));
                $szemlelet = strtoupper(trim(text(get_value($rowMeret, 'szemlelet_tipus'))));
                if ($szemlelet === '') {
                    $szemlelet = 'ALAPRAJZ';
                }
                $marany = floatval(get_value($rowMeret, 'marany'));
                $alaprajzIdOut = intval(get_value($rowMeret, 'alaprajz_id'));
                $falElemIdOut = intval(get_value($rowMeret, 'fal_elem_id'));
                $falHosszCm = floatval(get_value($rowMeret, 'fal_hossz_cm'));
                $falMagassagCm = floatval(get_value($rowMeret, 'fal_magassag_cm'));
            }
        }
        $stmtMeret->close();
    }
    $sql = "SELECT id, tipus, nev, ertek, x1, y1, x2, y2, mappa, belmagassag, szin, megjelenit FROM rajzelem WHERE rajzid=? ORDER BY id ASC";
    $stmt3 = $db->prepare($sql);
    if (!$stmt3) {
        return $empty;
    }
    $rid = strval($rajzId);
    $stmt3->bind_param('s', $rid);
    if (!$stmt3->execute()) {
        $stmt3->close();
        return $empty;
    }
    $elemRows = result_rows($stmt3);
    $stmt3->close();
    $out = array();
    $maxX = 0;
    $maxY = 0;
    foreach ($elemRows as $er) {
        $x1 = intval($er['x1']);
        $y1 = intval($er['y1']);
        $x2 = intval($er['x2']);
        $y2 = intval($er['y2']);
        $tipusInt = intval($er['tipus']);
        if ($tipusInt === 4) {
            if ($x2 <= 0) {
                $x2 = $ikonMeret;
            }
            if ($y2 <= 0) {
                $y2 = $ikonMeret;
            }
            $maxX = max($maxX, $x1 + $x2);
            $maxY = max($maxY, $y1 + $y2);
        } else {
            $maxX = max($maxX, $x1, $x2);
            $maxY = max($maxY, $y1, $y2);
        }
        $megjelenitRaw = get_value($er, 'megjelenit');
        $latszik = ($megjelenitRaw === null || $megjelenitRaw === '') ? true : (intval($megjelenitRaw) !== 0);
        $tipus = intval($er['tipus']);
        $nev = utf8_clean(text(get_value($er, 'nev')));
        $ertek = utf8_clean(text(get_value($er, 'ertek')));
        $tipusNev = ($tipus === 33) ? $nev : $ertek;
        $iconIkon = '';
        $iconUrl = '';
        $iconPngBase64 = '';
        if ($tipus === 4) {
            $iconIkon = mobile_resolve_icon_key($db, $ertek, $nev);
            if ($iconIkon !== '') {
                $iconUrl = mobile_public_icon_url($iconIkon);
                $iconPngBase64 = mobile_read_icon_base64($iconIkon);
            }
            if ($iconPngBase64 === '') {
                foreach (array($iconIkon, '101') as $tryKey) {
                    if ($tryKey === '') {
                        continue;
                    }
                    $iconPngBase64 = mobile_read_icon_base64($tryKey);
                    if ($iconPngBase64 !== '') {
                        if ($iconIkon === '') {
                            $iconIkon = $tryKey;
                            $iconUrl = mobile_public_icon_url($iconIkon);
                        }
                        break;
                    }
                }
            }
            if ($iconPngBase64 === '') {
                $iconPngBase64 = mobile_default_icon_png_base64();
                if ($iconIkon === '') {
                    $iconIkon = '101';
                    $iconUrl = mobile_public_icon_url('101');
                }
            }
        }
        $out[] = array(
            'id' => intval($er['id']),
            'tipus' => $tipus,
            'nev' => $nev,
            'ertek' => $ertek,
            'tipus_nev' => $tipusNev,
            'icon_ikon' => $iconIkon,
            'icon_url' => $iconUrl,
            'icon_png_base64' => $iconPngBase64,
            'x1' => $x1,
            'y1' => $y1,
            'x2' => $x2,
            'y2' => $y2,
            'mappa' => intval($er['mappa']),
            'belmagassag' => floatval($er['belmagassag']),
            'szin' => text(get_value($er, 'szin')),
            'megjelenit' => $latszik
        );
    }
    $coordRefW = max($maxX, 1);
    $coordRefH = max($maxY, 1);
    $syncMarkers = array();
    if ($szemlelet === 'ALAPRAJZ' || $szemlelet === '') {
        $syncMarkers = mobile_plan_sync_markers($db, $rajzId, $elemRows, $marany > 0 ? $marany : 1.0);
    }
    list($previewPixelW, $previewPixelH) = mobile_plan_preview_pixel_size($rajzId);
    $falWallMeta = null;
    if ($szemlelet === 'FALNEZET' && $falElemIdOut > 0) {
        $wallRow = mobile_plan_element_fetch($db, $falElemIdOut);
        if ($wallRow) {
            $falWallMeta = mobile_parse_falmeta_labels(text(get_value($wallRow, 'ertek')));
        }
    }
    $payload = array(
        'items' => $out,
        'coord_ref_width' => $coordRefW,
        'coord_ref_height' => $coordRefH,
        'plan_image_width' => $planImageWidth,
        'plan_image_height' => $planImageHeight,
        'preview_pixel_width' => $previewPixelW,
        'preview_pixel_height' => $previewPixelH,
        'sync_markers' => $syncMarkers,
        'preview_url' => mobile_public_plan_preview_url($rajzId),
        'ikon_meret' => $ikonMeret,
        'coord_space' => 'image_pixels',
        'szemlelet_tipus' => $szemlelet,
        'marany' => $marany,
        'alaprajz_id' => $alaprajzIdOut,
        'fal_elem_id' => $falElemIdOut,
        'fal_hossz_cm' => $falHosszCm,
        'fal_magassag_cm' => $falMagassagCm
    );
    if ($falWallMeta !== null) {
        $payload['fal_wall_meta'] = $falWallMeta;
    }
    return $payload;
}

function mobile_plan_szerk_filename($fileName)
{
    $fileName = trim(strval($fileName));
    if ($fileName === '') {
        return '';
    }
    if (preg_match('/_szerk\.(png|jpg|jpeg)$/i', $fileName)) {
        return $fileName;
    }
    $dot = strrpos($fileName, '.');
    if ($dot === false) {
        return $fileName . '_szerk.png';
    }
    $stem = substr($fileName, 0, $dot);
    $ext = substr($fileName, $dot);
    return $stem . '_szerk' . $ext;
}

function mobile_plan_previews_dir()
{
    $dir = __DIR__ . '/plan_previews';
    if (!is_dir($dir)) {
        @mkdir($dir, 0755, true);
    }
    return $dir;
}

function mobile_plan_preview_pixel_size($rajzId)
{
    $id = intval($rajzId);
    if ($id <= 0) {
        return array(0, 0);
    }
    $path = mobile_plan_previews_dir() . '/' . $id . '.png';
    if (!is_readable($path)) {
        return array(0, 0);
    }
    $info = @getimagesize($path);
    if (!$info || intval($info[0]) <= 0 || intval($info[1]) <= 0) {
        return array(0, 0);
    }
    return array(intval($info[0]), intval($info[1]));
}

function mobile_public_plan_preview_url($rajzId)
{
    $id = intval($rajzId);
    if ($id <= 0) {
        return '';
    }
    $path = mobile_plan_previews_dir() . '/' . $id . '.png';
    if (!is_readable($path)) {
        return '';
    }
    $scriptDir = str_replace('\\', '/', dirname(isset($_SERVER['SCRIPT_NAME']) ? $_SERVER['SCRIPT_NAME'] : ''));
    $base = isset($_SERVER['REQUEST_SCHEME']) ? $_SERVER['REQUEST_SCHEME'] : 'https';
    $host = isset($_SERVER['HTTP_HOST']) ? $_SERVER['HTTP_HOST'] : 'borotakft.hu';
    return $base . '://' . $host . rtrim($scriptDir, '/') . '/plan_previews/' . $id . '.png';
}

function mobile_upload_plan_preview($rajzId)
{
    $id = intval($rajzId);
    if ($id <= 0) {
        json_response(400, array('ok' => false, 'error' => 'Ervenytelen rajz azonosito'));
    }
    $body = file_get_contents('php://input');
    if ($body === false || $body === '') {
        json_response(400, array('ok' => false, 'error' => 'Ures feltoltes'));
    }
    $dir = mobile_plan_previews_dir();
    $dest = $dir . '/' . $id . '.png';
    if (@file_put_contents($dest, $body) === false) {
        json_response(500, array('ok' => false, 'error' => 'Mentés sikertelen'));
    }
    json_response(200, array(
        'ok' => true,
        'rajz_id' => $id,
        'preview_url' => mobile_public_plan_preview_url($id),
        'updated_at' => filemtime($dest) ?: time()
    ));
}

function mobile_serve_plan_preview($rajzId)
{
    $id = intval($rajzId);
    if ($id <= 0) {
        http_response_code(404);
        exit;
    }
    $path = mobile_plan_previews_dir() . '/' . $id . '.png';
    if (!is_readable($path)) {
        http_response_code(404);
        exit;
    }
    $mtime = filemtime($path);
    header('Content-Type: image/png');
    header('Cache-Control: public, max-age=300');
    if ($mtime) {
        header('Last-Modified: ' . gmdate('D, d M Y H:i:s', $mtime) . ' GMT');
    }
    readfile($path);
    exit;
}

function mobile_read_icon_base64($iconKey)
{
    $safe = preg_replace('/[^a-zA-Z0-9_\-]/', '', $iconKey);
    if ($safe === '') {
        return '';
    }
    foreach (mobile_icon_file_candidates($safe) as $path) {
        if (!is_readable($path)) {
            continue;
        }
        $size = filesize($path);
        if ($size === false || $size <= 0 || $size > 96000) {
            continue;
        }
        $raw = file_get_contents($path);
        if ($raw === false || $raw === '') {
            continue;
        }
        return base64_encode($raw);
    }
    return '';
}

function mobile_default_icon_png_base64()
{
    static $cached = null;
    if ($cached !== null) {
        return $cached;
    }
    $fromDisk = mobile_read_icon_base64('101');
    if ($fromDisk !== '') {
        $cached = $fromDisk;
        return $cached;
    }
    if (!function_exists('imagecreatetruecolor')) {
        $cached = '';
        return $cached;
    }
    $w = 32;
    $h = 32;
    $img = imagecreatetruecolor($w, $h);
    imagealphablending($img, false);
    imagesavealpha($img, true);
    $trans = imagecolorallocatealpha($img, 0, 0, 0, 127);
    imagefill($img, 0, 0, $trans);
    $fg = imagecolorallocate($img, 40, 40, 40);
    imagefilledellipse($img, 16, 16, 26, 26, $fg);
    $hi = imagecolorallocate($img, 220, 40, 40);
    imagefilledrectangle($img, 14, 8, 18, 22, $hi);
    ob_start();
    imagepng($img);
    imagedestroy($img);
    $cached = base64_encode(ob_get_clean());
    return $cached;
}

function mobile_normalize_icon_ref($ref)
{
    $ref = trim(strval($ref));
    if ($ref === '') {
        return '';
    }
    if (preg_match('/^\[Feltöltött\]\s*/iu', $ref)) {
        $ref = preg_replace('/^\[Feltöltött\]\s*/iu', '', $ref);
    }
    if (stripos($ref, 'file:') === 0) {
        $ref = substr($ref, 5);
    }
    if (preg_match('/[\\\\\\/]/', $ref)) {
        $ref = preg_replace('/\.(png|jpg|jpeg|gif)$/i', '', basename($ref));
    }
    return $ref;
}

function mobile_resolve_icon_key($db, $ertek, $nev)
{
    foreach (array($ertek, $nev) as $ref) {
        $ref = mobile_normalize_icon_ref($ref);
        if ($ref === '') {
            continue;
        }
        $ikon = mobile_lookup_eszkoz_ikon($db, $ref);
        if ($ikon !== '') {
            return $ikon;
        }
        $safe = preg_replace('/[^a-zA-Z0-9_\-]/', '', $ref);
        if ($safe !== '') {
            return $safe;
        }
    }
    return '';
}

function mobile_plan_icons_dir()
{
    $dir = __DIR__ . '/plan_icons';
    if (!is_dir($dir)) {
        @mkdir($dir, 0755, true);
    }
    return $dir;
}

function mobile_public_icon_url($iconKey)
{
    $safe = preg_replace('/[^a-zA-Z0-9_\-]/', '', $iconKey);
    if ($safe === '') {
        return '';
    }
    $scriptDir = str_replace('\\', '/', dirname(isset($_SERVER['SCRIPT_NAME']) ? $_SERVER['SCRIPT_NAME'] : ''));
    $base = isset($_SERVER['REQUEST_SCHEME']) ? $_SERVER['REQUEST_SCHEME'] : 'https';
    $host = isset($_SERVER['HTTP_HOST']) ? $_SERVER['HTTP_HOST'] : 'borotakft.hu';
    return $base . '://' . $host . rtrim($scriptDir, '/') . '/plan_icons/' . $safe . '.png';
}

function mobile_lookup_eszkoz_ikon($db, $ref)
{
    if (!$db || $ref === '') {
        return '';
    }
    $ref = mobile_normalize_icon_ref($ref);
    if ($ref === '') {
        return '';
    }
    $candidates = array($ref);
    $safe = preg_replace('/[^a-zA-Z0-9_\-]/', '', $ref);
    if ($safe !== '' && !in_array($safe, $candidates, true)) {
        $candidates[] = $safe;
    }
    foreach ($candidates as $key) {
        $stmt = $db->prepare('SELECT ikon FROM eszkozok WHERE ikon=? OR nev=? LIMIT 1');
        if (!$stmt) {
            continue;
        }
        $stmt->bind_param('ss', $key, $key);
        if ($stmt->execute()) {
            $res = $stmt->get_result();
            $row = $res ? $res->fetch_assoc() : null;
            $stmt->close();
            if ($row) {
                $ikon = mobile_icon_key_from_db_value(get_value($row, 'ikon'));
                if ($ikon !== '') {
                    return $ikon;
                }
            }
        } else {
            $stmt->close();
        }
    }
    $like = '%' . $ref . '%';
    $stmt2 = $db->prepare('SELECT ikon FROM eszkozok WHERE nev LIKE ? AND ikon IS NOT NULL AND ikon <> \'\' ORDER BY CHAR_LENGTH(ikon) ASC LIMIT 1');
    if ($stmt2) {
        $stmt2->bind_param('s', $like);
        if ($stmt2->execute()) {
            $res2 = $stmt2->get_result();
            $row2 = $res2 ? $res2->fetch_assoc() : null;
            $stmt2->close();
            if ($row2) {
                $ikon = mobile_icon_key_from_db_value(get_value($row2, 'ikon'));
                if ($ikon !== '') {
                    return $ikon;
                }
            }
        } else {
            $stmt2->close();
        }
    }
    return '';
}

function mobile_icon_key_from_db_value($ikonRaw)
{
    $ikon = trim(strval($ikonRaw));
    if ($ikon === '') {
        return '';
    }
    $ikon = mobile_normalize_icon_ref($ikon);
    if ($ikon === '') {
        return '';
    }
    return preg_replace('/[^a-zA-Z0-9_\-]/', '', preg_replace('/\.(png|jpg|jpeg|gif)$/i', '', basename($ikon)));
}

function mobile_icon_index($db)
{
    $items = array();
    $seen = array();
    $add = function ($key, $updatedAt) use (&$items, &$seen) {
        $safe = preg_replace('/[^a-zA-Z0-9_\-]/', '', $key);
        if ($safe === '' || isset($seen[$safe])) {
            return;
        }
        $seen[$safe] = true;
        $items[] = array('key' => $safe, 'updated_at' => intval($updatedAt));
    };
    if ($db) {
        $res = $db->query("SELECT DISTINCT ikon FROM eszkozok WHERE ikon IS NOT NULL AND ikon <> ''");
        if ($res) {
            while ($row = $res->fetch_assoc()) {
                $ikon = mobile_normalize_icon_ref(get_value($row, 'ikon'));
                if ($ikon !== '') {
                    $add($ikon, 0);
                }
            }
            $res->free();
        }
        $res2 = $db->query("SELECT DISTINCT ertek FROM rajzelem WHERE tipus='4' AND ertek IS NOT NULL AND ertek <> ''");
        if ($res2) {
            while ($row = $res2->fetch_assoc()) {
                $ertek = mobile_normalize_icon_ref(get_value($row, 'ertek'));
                if ($ertek !== '') {
                    $add($ertek, 0);
                }
            }
            $res2->free();
        }
    }
    $dir = mobile_plan_icons_dir();
    foreach (glob($dir . '/*.png') as $path) {
        $name = preg_replace('/\.png$/i', '', basename($path));
        $add($name, @filemtime($path) ?: 0);
    }
    usort($items, function ($a, $b) {
        return strcmp($a['key'], $b['key']);
    });
    return array('items' => $items);
}

function mobile_write_icon_png($safe, $body)
{
    $dir = mobile_plan_icons_dir();
    $dest = $dir . '/' . $safe . '.png';
    if (strlen($body) >= 8 && substr($body, 0, 8) === "\x89PNG\r\n\x1a\n") {
        if (@file_put_contents($dest, $body) !== false) {
            return $dest;
        }
    }
    if (!function_exists('imagecreatefromstring')) {
        return '';
    }
    $img = @imagecreatefromstring($body);
    if ($img === false) {
        return '';
    }
    imagealphablending($img, false);
    imagesavealpha($img, true);
    $ok = @imagepng($img, $dest);
    imagedestroy($img);
    return $ok ? $dest : '';
}

function mobile_upload_plan_icon($iconFile)
{
    $raw = urldecode(strval($iconFile));
    $base = preg_replace('/\.(png|jpg|jpeg|gif)$/i', '', basename($raw));
    $safe = preg_replace('/[^a-zA-Z0-9_\-]/', '', $base);
    if ($safe === '') {
        json_response(400, array('ok' => false, 'error' => 'Ervenytelen ikon azonosito'));
    }
    $body = file_get_contents('php://input');
    if ($body === false || $body === '') {
        if (isset($_FILES['file']) && is_uploaded_file($_FILES['file']['tmp_name'])) {
            $body = file_get_contents($_FILES['file']['tmp_name']);
        }
    }
    if ($body === false || $body === '') {
        json_response(400, array('ok' => false, 'error' => 'Ures feltoltes'));
    }
    $dest = mobile_write_icon_png($safe, $body);
    if ($dest === '') {
        json_response(400, array('ok' => false, 'error' => 'Nem ervenyes kep'));
    }
    json_response(200, array(
        'ok' => true,
        'key' => $safe,
        'updated_at' => filemtime($dest) ?: time()
    ));
}

function mobile_icon_file_candidates($safe)
{
    $paths = array(
        mobile_plan_icons_dir() . '/' . $safe . '.png',
        __DIR__ . '/../Kepek/Villamos_icon/' . $safe . '.png',
        __DIR__ . '/../../src/main/resources/Kepek/Villamos_icon/' . $safe . '.png',
        __DIR__ . '/../../target/classes/Kepek/Villamos_icon/' . $safe . '.png'
    );
    $extra = getenv('PLAN_ICON_DIRS');
    if ($extra !== false && trim($extra) !== '') {
        foreach (preg_split('/[;|,]/', $extra) as $dir) {
            $dir = rtrim(trim($dir), '\\/');
            if ($dir !== '') {
                $paths[] = $dir . DIRECTORY_SEPARATOR . $safe . '.png';
            }
        }
    }
    return $paths;
}

function mobile_serve_plan_icon($db, $iconFile)
{
    $raw = urldecode(strval($iconFile));
    $base = preg_replace('/\.(png|jpg|jpeg|gif)$/i', '', basename($raw));
    if ($base === '') {
        http_response_code(404);
        exit;
    }
    $keys = array($base);
    if ($db) {
        $fromDb = mobile_lookup_eszkoz_ikon($db, $base);
        if ($fromDb !== '' && !in_array($fromDb, $keys, true)) {
            $keys[] = $fromDb;
        }
    }
    foreach ($keys as $key) {
        $safe = preg_replace('/[^a-zA-Z0-9_\-]/', '', $key);
        if ($safe === '') {
            continue;
        }
        foreach (mobile_icon_file_candidates($safe) as $path) {
            if (is_readable($path)) {
                $mtime = filemtime($path);
                header('Content-Type: image/png');
                header('Cache-Control: public, max-age=3600');
                if ($mtime) {
                    header('Last-Modified: ' . gmdate('D, d M Y H:i:s', $mtime) . ' GMT');
                }
                readfile($path);
                exit;
            }
        }
    }
    http_response_code(404);
    exit;
}

function resolve_document($db, $documentId)
{
    $decoded = decode_document_id($documentId);
    if (!$decoded) {
        return null;
    }
    $job = mobile_job_detail($db, $decoded['munka_id']);
    if (!$job) {
        return null;
    }
    $relativePath = str_replace('\\', '/', ltrim($decoded['relative_path'], '/'));
    foreach (job_document_dirs($job) as $root) {
        if (!is_dir($root)) {
            continue;
        }
        $fullPath = realpath($root . DIRECTORY_SEPARATOR . $relativePath);
        if (!$fullPath || !is_file($fullPath)) {
            continue;
        }
        $realRoot = realpath($root);
        if ($realRoot === false || strpos($fullPath, $realRoot) !== 0) {
            continue;
        }
        return array(
            'munka_id' => intval($decoded['munka_id']),
            'document_id' => $documentId,
            'relative_path' => $relativePath,
            'name' => basename($fullPath),
            'file' => $fullPath,
            'mime_type' => mime_type_for_file($fullPath)
        );
    }
    return null;
}

function mobile_annotations($db, $documentId)
{
    $stmt = $db->prepare("SELECT id, created_at, munka_id, document_id, document_name, page_number, anchor_x, anchor_y, note, created_by
        FROM mobile_document_annotation WHERE document_id=? ORDER BY created_at DESC, id DESC");
    if (!$stmt) {
        throw new Exception('Megjegyzés lekérdezési hiba.');
    }
    $stmt->bind_param('s', $documentId);
    $stmt->execute();
    $rows = result_rows($stmt);
    $stmt->close();
    foreach ($rows as &$row) {
        $row['id'] = intval($row['id']);
        $row['munka_id'] = intval($row['munka_id']);
        $row['page_number'] = nullable_int($row['page_number']);
    }
    return $rows;
}

function mobile_add_annotation($db, $jobId, $documentId, $documentName, $pageNumber, $anchorX, $anchorY, $note, $createdBy)
{
    $stmt = $db->prepare("INSERT INTO mobile_document_annotation(munka_id, document_id, document_name, page_number, anchor_x, anchor_y, note, created_by)
        VALUES(?,?,?,?,?,?,?,?)");
    if (!$stmt) {
        throw new Exception('Megjegyzés mentési hiba.');
    }
    $safePage = $pageNumber !== null && $pageNumber > 0 ? intval($pageNumber) : null;
    $safeX = $anchorX !== null ? floatval($anchorX) : null;
    $safeY = $anchorY !== null ? floatval($anchorY) : null;
    $safeNote = trim($note);
    $safeBy = first_non_blank(array($createdBy, 'mobile'));
    $stmt->bind_param('issdddss', $jobId, $documentId, $documentName, $safePage, $safeX, $safeY, $safeNote, $safeBy);
    $ok = $stmt->execute();
    $insertId = $ok ? intval($db->insert_id) : -1;
    $stmt->close();
    return $insertId;
}

function mobile_job_photos_base_dir()
{
    $dir = __DIR__ . '/data/mobile-job-photos';
    if (!is_dir($dir)) {
        @mkdir($dir, 0755, true);
    }
    return $dir;
}

function mobile_job_photo_file_path($jobId, $photoId, $fileName)
{
    $jobDir = mobile_job_photos_base_dir() . '/' . intval($jobId);
    if (!is_dir($jobDir)) {
        @mkdir($jobDir, 0755, true);
    }
    $safeName = preg_replace('/[^a-zA-Z0-9._-]/', '_', strval($fileName));
    if ($safeName === '') {
        $safeName = 'photo_' . intval($photoId) . '.jpg';
    }
    return $jobDir . '/' . $safeName;
}

function mobile_job_photo_image_url($jobId, $photoId)
{
    return '/api/mobile/jobs/' . intval($jobId) . '/photos/' . intval($photoId) . '/image';
}

function mobile_job_photos_list($db, $jobId)
{
    $stmt = $db->prepare("SELECT id, created_at, munka_id, file_name, mime_type, caption, created_by
        FROM mobile_job_photo WHERE munka_id=? ORDER BY created_at DESC, id DESC");
    if (!$stmt) {
        throw new Exception('Projekt kepek lekerdezesi hiba.');
    }
    $stmt->bind_param('i', $jobId);
    $stmt->execute();
    $rows = result_rows($stmt);
    $stmt->close();
    $out = array();
    foreach ($rows as $row) {
        $id = intval($row['id']);
        $out[] = array(
            'id' => $id,
            'created_at' => text(get_value($row, 'created_at')),
            'munka_id' => intval($row['munka_id']),
            'mime_type' => text(get_value($row, 'mime_type')),
            'caption' => utf8_clean(text(get_value($row, 'caption'))),
            'created_by' => text(get_value($row, 'created_by')),
            'image_url' => mobile_job_photo_image_url($jobId, $id)
        );
    }
    return $out;
}

function mobile_job_photo_upload($db, $jobId, $body, $createdBy)
{
    if ($jobId <= 0 || !mobile_job_detail($db, $jobId)) {
        return null;
    }
    $rawB64 = text(get_value($body, 'image_base64'));
    if ($rawB64 === '') {
        return null;
    }
    if (strpos($rawB64, 'base64,') !== false) {
        $rawB64 = substr($rawB64, strpos($rawB64, 'base64,') + 7);
    }
    $binary = base64_decode($rawB64, true);
    if ($binary === false || strlen($binary) < 16) {
        return null;
    }
    if (strlen($binary) > 12 * 1024 * 1024) {
        throw new Exception('A kep tul nagy (max 12 MB).');
    }
    $mime = text(get_value($body, 'mime_type'));
    if ($mime === '') {
        $mime = 'image/jpeg';
    }
    $ext = 'jpg';
    if (stripos($mime, 'png') !== false) {
        $ext = 'png';
    } elseif (stripos($mime, 'webp') !== false) {
        $ext = 'webp';
    }
    $caption = utf8_clean(text(get_value($body, 'caption')));
    $by = first_non_blank(array($createdBy, 'mobile'));
    $placeholder = 'pending.' . $ext;
    $stmt = $db->prepare("INSERT INTO mobile_job_photo(munka_id, file_name, mime_type, caption, created_by) VALUES(?,?,?,?,?)");
    if (!$stmt) {
        throw new Exception('Projekt kep mentesi hiba.');
    }
    $stmt->bind_param('issss', $jobId, $placeholder, $mime, $caption, $by);
    if (!$stmt->execute()) {
        $stmt->close();
        return null;
    }
    $photoId = intval($db->insert_id);
    $stmt->close();
    $fileName = 'photo_' . $photoId . '.' . $ext;
    $path = mobile_job_photo_file_path($jobId, $photoId, $fileName);
    if (@file_put_contents($path, $binary) === false) {
        $del = $db->prepare("DELETE FROM mobile_job_photo WHERE id=? AND munka_id=?");
        if ($del) {
            $del->bind_param('ii', $photoId, $jobId);
            $del->execute();
            $del->close();
        }
        return null;
    }
    $upd = $db->prepare("UPDATE mobile_job_photo SET file_name=? WHERE id=? AND munka_id=?");
    if ($upd) {
        $upd->bind_param('sii', $fileName, $photoId, $jobId);
        $upd->execute();
        $upd->close();
    }
    return array(
        'id' => $photoId,
        'munka_id' => $jobId,
        'mime_type' => $mime,
        'caption' => $caption,
        'created_by' => $by,
        'image_url' => mobile_job_photo_image_url($jobId, $photoId)
    );
}

function mobile_job_photo_update_caption($db, $jobId, $photoId, $caption)
{
    $caption = utf8_clean($caption);
    $stmt = $db->prepare("UPDATE mobile_job_photo SET caption=? WHERE id=? AND munka_id=?");
    if (!$stmt) {
        throw new Exception('Kep szoveg mentesi hiba.');
    }
    $stmt->bind_param('sii', $caption, $photoId, $jobId);
    $ok = $stmt->execute();
    $stmt->close();
    if (!$ok) {
        return null;
    }
    $rows = mobile_job_photos_list($db, $jobId);
    foreach ($rows as $row) {
        if (intval($row['id']) === $photoId) {
            return $row;
        }
    }
    return null;
}

function mobile_serve_job_photo($db, $jobId, $photoId)
{
    $stmt = $db->prepare("SELECT file_name, mime_type FROM mobile_job_photo WHERE id=? AND munka_id=? LIMIT 1");
    if (!$stmt) {
        throw new Exception('Kep lekerdezesi hiba.');
    }
    $stmt->bind_param('ii', $photoId, $jobId);
    $stmt->execute();
    $res = $stmt->get_result();
    $row = $res ? $res->fetch_assoc() : null;
    $stmt->close();
    if (!$row) {
        json_response(404, array('ok' => false, 'error' => 'Kep nem talalhato'));
    }
    $path = mobile_job_photo_file_path($jobId, $photoId, text(get_value($row, 'file_name')));
    if (!is_file($path)) {
        json_response(404, array('ok' => false, 'error' => 'Kep fajl nem talalhato'));
    }
    $mime = text(get_value($row, 'mime_type'));
    if ($mime === '') {
        $mime = mime_type_for_file($path);
    }
    header('Content-Type: ' . $mime);
    header('Cache-Control: private, max-age=3600');
    readfile($path);
    exit;
}

function mobile_inventory_categories($db)
{
    $items = array(
        array('id' => 0, 'nev' => 'Termékek', 'fomappa' => -1, 'pozicio' => 0)
    );
    $sql = "SELECT id, nev, fomappa, pozicio FROM kategoriak ORDER BY pozicio ASC, nev ASC";
    $result = $db->query($sql);
    if ($result) {
        while ($row = $result->fetch_assoc()) {
            $items[] = array(
                'id' => intval($row['id']),
                'nev' => utf8_clean(text(get_value($row, 'nev'))),
                'fomappa' => intval($row['fomappa']),
                'pozicio' => intval($row['pozicio'])
            );
        }
        $result->close();
    }
    return $items;
}

function mobile_inventory_products($db, $categoryId, $query, $mode)
{
    $categoryId = max(0, intval($categoryId));
    $q = strtolower(trim(strval($query)));
    $like = '%' . $db->real_escape_string($q) . '%';
    $searchSql = '';
    if ($q !== '') {
        $searchSql = " AND LOWER(t.nev) LIKE '" . $like . "'";
    }
    $categorySql = '';
    if ($categoryId > 0) {
        $categorySql = " AND t.kategoria IN (
            WITH RECURSIVE subcategories AS (
              SELECT id FROM kategoriak WHERE id = " . $categoryId . "
              UNION ALL
              SELECT k.id FROM kategoriak k INNER JOIN subcategories s ON k.fomappa = s.id
            )
            SELECT id FROM subcategories
        )";
    }
    if ($mode === 'qty') {
        $sql = "SELECT t.id, t.nev, t.egyseg, t.egyseg2,
                SUM(COALESCE(l.mennyiseg, 0)) AS mennyiseg
            FROM termekek t
            LEFT JOIN leltar l ON l.termek_nev = t.nev
            WHERE 1=1" . $categorySql . $searchSql . "
            GROUP BY t.id, t.nev, t.egyseg, t.egyseg2
            ORDER BY t.nev ASC
            LIMIT 800";
        $result = $db->query($sql);
        if (!$result) {
            throw new Exception('Keszlet lekerdezesi hiba.');
        }
        $items = array();
        while ($row = $result->fetch_assoc()) {
            $items[] = array(
                'id' => intval($row['id']),
                'nev' => utf8_clean(text(get_value($row, 'nev'))),
                'egyseg' => text(get_value($row, 'egyseg')),
                'egyseg2' => text(get_value($row, 'egyseg2')),
                'mennyiseg' => round(floatval($row['mennyiseg']), 2)
            );
        }
        $result->close();
        return array('ok' => true, 'mode' => 'qty', 'total_netto' => 0, 'items' => $items);
    }
    $sql = "SELECT DISTINCT t.id, t.nev, t.egyseg, t.egyseg2,
            ta.netto_ar, ta.brutto_ar, b.Nev AS besz_nev, l.mennyiseg
        FROM termekek t
        LEFT JOIN termek_arak ta ON t.id = ta.termekid
        LEFT JOIN beszallitok b ON b.id = ta.besz_id
        LEFT JOIN leltar l ON l.termek_nev = t.nev AND l.beszallito = b.id
        WHERE 1=1" . $categorySql . $searchSql . "
        UNION
        SELECT DISTINCT t.id, t.nev, t.egyseg, t.egyseg2,
            ta.netto_ar, ta.brutto_ar, b.Nev AS besz_nev, l.mennyiseg
        FROM termekek t
        LEFT JOIN leltar l ON l.termek_nev = t.nev
        LEFT JOIN beszallitok b ON b.id = l.beszallito
        LEFT JOIN termek_arak ta ON t.id = ta.termekid AND ta.besz_id = b.id
        WHERE ta.termekid IS NULL" . $categorySql . $searchSql . "
        ORDER BY nev ASC
        LIMIT 1200";
    $result = $db->query($sql);
    if (!$result) {
        throw new Exception('Keszlet lekerdezesi hiba.');
    }
    $items = array();
    $totalNetto = 0.0;
    while ($row = $result->fetch_assoc()) {
        $menny = floatval(get_value($row, 'mennyiseg'));
        $netto = floatval(get_value($row, 'netto_ar'));
        $brutto = floatval(get_value($row, 'brutto_ar'));
        $osszNetto = round($netto * $menny, 2);
        $osszBrutto = round($brutto * $menny, 2);
        $totalNetto += $osszNetto;
        $items[] = array(
            'id' => intval($row['id']),
            'nev' => utf8_clean(text(get_value($row, 'nev'))),
            'egyseg' => text(get_value($row, 'egyseg')),
            'egyseg2' => text(get_value($row, 'egyseg2')),
            'beszallito' => utf8_clean(text(get_value($row, 'besz_nev'))),
            'netto_ar' => round($netto, 2),
            'brutto_ar' => round($brutto, 2),
            'mennyiseg' => round($menny, 2),
            'ossz_netto' => $osszNetto,
            'ossz_brutto' => $osszBrutto
        );
    }
    $result->close();
    return array(
        'ok' => true,
        'mode' => 'priced',
        'total_netto' => round($totalNetto, 2),
        'items' => $items
    );
}

function submit_voice_single($db, $body)
{
    $rawText = text(get_value($body, 'raw_text'));
    if ($rawText === '') {
        throw new Exception('Nincs feldolgozható szöveg.');
    }
    $item = create_voice_item($db, $body, array('source_mode' => 'SINGLE'));
    return array(
        'ok' => true,
        'mode' => 'SINGLE',
        'id' => intval($item['id']),
        'item' => $item
    );
}

function submit_voice_batch($db, $body)
{
    $rawText = text(get_value($body, 'raw_text'));
    if ($rawText === '') {
        throw new Exception('Nincs batch feldolgozható szöveg.');
    }
    $itemsText = preg_split('/[\r\n;]+/', $rawText);
    $cleanItems = array();
    foreach ($itemsText as $line) {
        $line = trim($line);
        if ($line !== '') {
            $cleanItems[] = $line;
        }
    }
    if (empty($cleanItems)) {
        $cleanItems[] = $rawText;
    }

    $movement = strtoupper(first_non_blank(array(text(get_value($body, 'movement_type')), 'KI')));
    $projectHint = text(get_value($body, 'project_hint'));
    $deviceId = text(get_value($body, 'device_id'));
    $speechAlternatives = serialize_alternatives(get_value($body, 'speech_alternatives'));
    $speechConfidence = default_float(get_value($body, 'speech_confidence'), 0.0);

    $count = count($cleanItems);
    $sql = "INSERT INTO ai_voice_batch(raw_text, movement_type, project_hint, device_id, speech_alternatives, speech_confidence, extracted_project_phrase, extracted_note, ai_source, item_count, status) VALUES("
        . sql_string($db, $rawText) . ","
        . sql_string($db, $movement) . ","
        . sql_nullable_string($db, $projectHint) . ","
        . sql_nullable_string($db, $deviceId) . ","
        . sql_nullable_string($db, $speechAlternatives) . ","
        . sql_float($speechConfidence) . ","
        . sql_nullable_string($db, $projectHint) . ","
        . "NULL,"
        . sql_string($db, 'fallback') . ","
        . intval($count) . ","
        . sql_string($db, 'PROCESSING')
        . ")";
    query_or_throw($db, $sql);
    $batchId = intval($db->insert_id);

    $outItems = array();
    $sequence = 1;
    foreach ($cleanItems as $line) {
        $lineBody = $body;
        $lineBody['raw_text'] = $line;
        $lineBody['batch_id'] = $batchId;
        $lineBody['source_mode'] = 'BATCH';
        $lineBody['source_sequence'] = $sequence;
        $outItems[] = create_voice_item($db, $lineBody, array('source_mode' => 'BATCH', 'source_sequence' => $sequence));
        $sequence++;
    }

    query_ignore($db, "UPDATE ai_voice_batch SET status='DONE', item_count=" . intval(count($outItems)) . " WHERE id=" . intval($batchId));

    return array(
        'ok' => true,
        'mode' => 'BATCH',
        'batch_id' => $batchId,
        'items' => $outItems
    );
}

function create_voice_item($db, $body, $overrides)
{
    $request = is_array($body) ? $body : array();
    foreach ($overrides as $key => $value) {
        $request[$key] = $value;
    }

    $rawText = text(get_value($request, 'raw_text'));
    $parsed = parse_voice_item(
        $rawText,
        text(get_value($request, 'movement_type')),
        nullable_float(get_value($request, 'qty')),
        text(get_value($request, 'unit'))
    );
    $projectHint = text(get_value($request, 'project_hint'));
    $productPhrase = first_non_blank(array(text(get_value($parsed, 'query')), $rawText));
    $projectPhrase = $projectHint;
    $productMatch = ai_best_product($db, $productPhrase);
    $jobMatch = ai_best_job($db, $projectPhrase);

    $batchId = nullable_int(get_value($request, 'batch_id'));
    $sourceMode = strtoupper(first_non_blank(array(text(get_value($request, 'source_mode')), 'SINGLE')));
    $sourceSequence = nullable_int(get_value($request, 'source_sequence'));
    $qty = default_float(get_value($parsed, 'qty'), 1.0);
    $unit = first_non_blank(array(text(get_value($parsed, 'unit')), 'db'));
    $deviceId = text(get_value($request, 'device_id'));
    $speechAlternatives = serialize_alternatives(get_value($request, 'speech_alternatives'));
    $speechConfidence = default_float(get_value($request, 'speech_confidence'), 0.0);
    $productConfidence = default_float(get_value($productMatch, 'confidence'), 0.0);
    $jobConfidence = default_float(get_value($jobMatch, 'confidence'), 0.0);
    $confidence = max($productConfidence, $jobConfidence);
    $matchedTermekId = nullable_int(get_value($productMatch, 'termek_id'));
    $matchedMunkaId = nullable_int(get_value($jobMatch, 'munka_id'));
    $matchedTermekNev = text(get_value($productMatch, 'termek_nev'));
    $matchedMunkanev = text(get_value($jobMatch, 'munkanev'));

    $sql = "INSERT INTO ai_voice_item(
        batch_id, source_mode, source_sequence, raw_text, movement_type, qty, unit, project_hint, device_id, speech_alternatives, speech_confidence,
        parsed_query, extracted_product_phrase, extracted_project_phrase, extracted_note, ai_source,
        matched_termek_id, matched_termek_nev, matched_munka_id, matched_munkanev, product_confidence, project_confidence, confidence,
        review_termek_id, review_termek_nev, review_munka_id, review_munkanev, review_qty, review_unit, status
    ) VALUES("
        . sql_nullable_int($batchId) . ","
        . sql_string($db, $sourceMode) . ","
        . sql_nullable_int($sourceSequence) . ","
        . sql_string($db, $rawText) . ","
        . sql_string($db, get_value($parsed, 'movement')) . ","
        . sql_float($qty) . ","
        . sql_string($db, $unit) . ","
        . sql_nullable_string($db, $projectHint) . ","
        . sql_nullable_string($db, $deviceId) . ","
        . sql_nullable_string($db, $speechAlternatives) . ","
        . sql_float($speechConfidence) . ","
        . sql_nullable_string($db, text(get_value($parsed, 'query'))) . ","
        . sql_nullable_string($db, $productPhrase) . ","
        . sql_nullable_string($db, $projectPhrase) . ","
        . "NULL,"
        . sql_string($db, 'fallback') . ","
        . sql_nullable_int($matchedTermekId) . ","
        . sql_nullable_string($db, $matchedTermekNev) . ","
        . sql_nullable_int($matchedMunkaId) . ","
        . sql_nullable_string($db, $matchedMunkanev) . ","
        . sql_float($productConfidence) . ","
        . sql_float($jobConfidence) . ","
        . sql_float($confidence) . ","
        . sql_nullable_int($matchedTermekId) . ","
        . sql_nullable_string($db, $matchedTermekNev) . ","
        . sql_nullable_int($matchedMunkaId) . ","
        . sql_nullable_string($db, $matchedMunkanev) . ","
        . sql_float($qty) . ","
        . sql_string($db, $unit) . ","
        . sql_string($db, 'PENDING')
        . ")";
    query_or_throw($db, $sql);
    $itemId = intval($db->insert_id);

    return array(
        'id' => $itemId,
        'raw_text' => $rawText,
        'movement_type' => get_value($parsed, 'movement'),
        'qty' => $qty,
        'unit' => $unit,
        'extracted_product_phrase' => $productPhrase,
        'extracted_project_phrase' => $projectPhrase,
        'matched_termek_id' => $matchedTermekId,
        'matched_termek_nev' => $matchedTermekNev,
        'matched_munka_id' => $matchedMunkaId,
        'matched_munkanev' => $matchedMunkanev
    );
}

function ai_pending_items($db)
{
    $sql = "SELECT id, raw_text, movement_type, qty, unit, extracted_product_phrase, extracted_project_phrase,
            matched_termek_id, matched_termek_nev, matched_munka_id, matched_munkanev
            FROM ai_voice_item
            WHERE status='PENDING'
            ORDER BY IFNULL(batch_id, id) DESC, IFNULL(source_sequence, id) ASC, id ASC";
    $result = $db->query($sql);
    if (!$result) {
        throw new Exception('Függő lista lekérdezési hiba.');
    }
    $rows = array();
    while ($row = $result->fetch_assoc()) {
        $row['id'] = intval($row['id']);
        $row['qty'] = default_float($row['qty'], 0.0);
        $row['matched_termek_id'] = nullable_int($row['matched_termek_id']);
        $row['matched_munka_id'] = nullable_int($row['matched_munka_id']);
        $rows[] = $row;
    }
    $result->close();
    return $rows;
}

function ai_reject($db, $id, $reviewer, $note)
{
    $stmt = $db->prepare("UPDATE ai_voice_item SET status='REJECTED', review_note=?, reviewed_at=NOW(), reviewed_by=? WHERE id=?");
    if (!$stmt) {
        throw new Exception('Elutasítási hiba.');
    }
    $safeNote = $note;
    $safeReviewer = first_non_blank(array($reviewer, 'mobile'));
    $stmt->bind_param('ssi', $safeNote, $safeReviewer, $id);
    $stmt->execute();
    $stmt->close();
}

function ai_approve($db, $id, $reviewer, $note, $reviewTermekId, $reviewMunkaId, $reviewQty, $reviewUnit)
{
    ai_save_review($db, $id, $reviewTermekId, $reviewMunkaId, $reviewQty, $reviewUnit);

    $db->autocommit(false);
    try {
        $stmt = $db->prepare("SELECT movement_type,
            COALESCE(review_termek_id, matched_termek_id) AS termek_id,
            COALESCE(review_munka_id, matched_munka_id) AS munka_id,
            COALESCE(review_qty, qty) AS review_qty,
            COALESCE(NULLIF(review_unit,''), unit) AS review_unit,
            raw_text, parsed_query, extracted_product_phrase, extracted_project_phrase, project_hint
            FROM ai_voice_item WHERE id=? AND status='PENDING'");
        if (!$stmt) {
            throw new Exception('Jóváhagyási lekérdezési hiba.');
        }
        $stmt->bind_param('i', $id);
        $stmt->execute();
        $result = $stmt->get_result();
        $row = $result ? $result->fetch_assoc() : null;
        $stmt->close();
        if (!$row) {
            $db->rollback();
            $db->autocommit(true);
            return false;
        }

        $termekId = nullable_int($row['termek_id']);
        $munkaId = nullable_int($row['munka_id']);
        $qty = default_float($row['review_qty'], 0.0);
        $unit = first_non_blank(array(text($row['review_unit']), 'db'));
        $movementType = strtoupper(first_non_blank(array(text($row['movement_type']), 'KI')));
        if ($termekId === null || $munkaId === null || $qty <= 0) {
            $db->rollback();
            $db->autocommit(true);
            return false;
        }

        ai_book_inventory($db, $termekId, $munkaId, $movementType, $qty, $unit, $reviewer);
        ai_learn_approved_item($db, $row, $termekId, $munkaId);

        $stmt = $db->prepare("UPDATE ai_voice_item SET status='APPROVED', review_note=?, reviewed_at=NOW(), reviewed_by=? WHERE id=?");
        if (!$stmt) {
            throw new Exception('Jóváhagyási mentési hiba.');
        }
        $safeNote = $note;
        $safeReviewer = first_non_blank(array($reviewer, 'mobile'));
        $stmt->bind_param('ssi', $safeNote, $safeReviewer, $id);
        $stmt->execute();
        $stmt->close();

        $db->commit();
        $db->autocommit(true);
        return true;
    } catch (Exception $ex) {
        $db->rollback();
        $db->autocommit(true);
        throw $ex;
    }
}

function ai_save_review($db, $id, $reviewTermekId, $reviewMunkaId, $reviewQty, $reviewUnit)
{
    $reviewTermekNev = $reviewTermekId ? ai_product_name_by_id($db, $reviewTermekId) : null;
    $reviewMunkaNev = $reviewMunkaId ? ai_job_name_by_id($db, $reviewMunkaId) : null;
    $stmt = $db->prepare("UPDATE ai_voice_item SET review_termek_id=?, review_termek_nev=?, review_munka_id=?, review_munkanev=?, review_qty=?, review_unit=? WHERE id=?");
    if (!$stmt) {
        throw new Exception('Review mentési hiba.');
    }
    $safeUnit = trim($reviewUnit);
    if ($safeUnit === '') {
        $safeUnit = null;
    }
    $stmt->bind_param('isisdsi', $reviewTermekId, $reviewTermekNev, $reviewMunkaId, $reviewMunkaNev, $reviewQty, $safeUnit, $id);
    $stmt->execute();
    $stmt->close();
}

function start_voice_conversation($db, $auth, $body)
{
    $createdBy = first_non_blank(array(text(get_value($auth, 'sub')), 'mobile'));
    $deviceId = first_non_blank(array(text(get_value($body, 'device_id')), text(get_value($auth, 'device_id'))));
    $movementType = voice_conversation_normalize_movement(text(get_value($body, 'movement_type')));
    $selectedJobId = nullable_int(get_value($body, 'selected_job_id'));
    $selectedJob = $selectedJobId ? job_data_by_id($db, $selectedJobId) : null;
    $projectPhrase = $selectedJob ? text(get_value($selectedJob, 'munkanev')) : text(get_value($body, 'project_hint'));
    $seedConversation = array(
        'status' => 'ACTIVE',
        'movement_type' => $movementType,
        'project_phrase' => $projectPhrase,
        'munka_id' => $selectedJob ? intval(get_value($selectedJob, 'id')) : null,
        'munkanev' => $selectedJob ? text(get_value($selectedJob, 'munkanev')) : '',
        'termek_id' => null,
        'termek_name' => '',
        'qty' => null,
        'unit' => '',
        'pending_field' => null,
        'pending_product_choices' => array(),
        'pending_job_choices' => array(),
        'recorded_items' => array()
    );
    $pendingField = voice_conversation_next_field($seedConversation);
    $seedConversation['pending_field'] = $pendingField;
    $assistantText = voice_conversation_prompt($seedConversation, array(
        'products' => array(),
        'jobs' => array()
    ));

    $sql = "INSERT INTO ai_voice_conversation(created_by, device_id, source_mode, status, movement_type, project_phrase, munka_id, munkanev, assistant_text, pending_field, pending_product_choices_json, pending_job_choices_json, recorded_items_json)
        VALUES("
        . sql_string($db, $createdBy) . ","
        . sql_nullable_string($db, $deviceId) . ","
        . sql_string($db, 'PUSH_TO_TALK') . ","
        . sql_string($db, 'ACTIVE') . ","
        . sql_nullable_string($db, $movementType) . ","
        . sql_nullable_string($db, $projectPhrase) . ","
        . sql_nullable_int($selectedJob ? intval(get_value($selectedJob, 'id')) : null) . ","
        . sql_nullable_string($db, $selectedJob ? text(get_value($selectedJob, 'munkanev')) : '') . ","
        . sql_string($db, $assistantText) . ","
        . sql_nullable_string($db, $pendingField) . ","
        . "NULL,"
        . "NULL,"
        . "NULL"
        . ")";
    query_or_throw($db, $sql);
    $conversationId = intval($db->insert_id);
    store_voice_conversation_turn($db, $conversationId, 'assistant', $assistantText, array('event' => 'start'));
    return get_voice_conversation_response($db, $conversationId, $auth);
}

function get_voice_conversation_response($db, $conversationId, $auth)
{
    $conversation = load_voice_conversation($db, $conversationId, $auth);
    return build_voice_conversation_response($db, $conversation, array(
        'products' => array(),
        'jobs' => array()
    ));
}

function voice_conversation_turn($db, $conversationId, $auth, $body)
{
    $conversation = load_voice_conversation($db, $conversationId, $auth);
    $rawText = text(get_value($body, 'raw_text'));
    $explicitChoiceType = text(get_value($body, 'explicit_choice_type'));
    $explicitChoiceId = nullable_int(get_value($body, 'explicit_choice_id'));
    $explicitChoiceLabel = text(get_value($body, 'explicit_choice_label'));
    if ($rawText === '' && ($explicitChoiceId === null || $explicitChoiceId <= 0)) {
        throw new Exception('Üres válasz nem dolgozható fel.');
    }
    if (text(get_value($conversation, 'status')) === 'CANCELLED' || text(get_value($conversation, 'status')) === 'CONFIRMED') {
        return build_voice_conversation_response($db, $conversation, array(
            'products' => array(),
            'jobs' => array()
        ));
    }

    $normalized = normalize_text($rawText);
    store_voice_conversation_turn($db, intval(get_value($conversation, 'id')), 'user', first_non_blank(array($explicitChoiceLabel, $rawText)), array(
        'speech_confidence' => get_value($body, 'speech_confidence'),
        'speech_alternatives' => get_value($body, 'speech_alternatives'),
        'explicit_choice_type' => $explicitChoiceType,
        'explicit_choice_id' => $explicitChoiceId
    ));

    if ($explicitChoiceId !== null && $explicitChoiceId > 0) {
        voice_conversation_apply_explicit_choice($db, $conversation, $explicitChoiceType, $explicitChoiceId);
    }

    if (voice_conversation_is_cancel_text($normalized)) {
        return cancel_voice_conversation($db, $conversationId, $auth, array('note' => $rawText));
    }
    $choices = voice_conversation_apply_turn($db, $conversation, $rawText);
    if (!empty(get_value($conversation, '_finalize_now'))) {
        $reviewer = first_non_blank(array(text(get_value($auth, 'sub')), 'AI mobil'));
        try {
            $result = create_voice_items_from_conversation($db, $conversation, $reviewer, text(get_value($body, 'note')));
            $itemIds = get_value($result, 'item_ids');
            $createdCount = is_array($itemIds) ? count($itemIds) : 0;
            $conversation['status'] = 'CONFIRMED';
            $conversation['created_voice_item_id'] = $createdCount > 0 ? intval($itemIds[$createdCount - 1]) : null;
            $conversation['assistant_text'] = $createdCount <= 1 ? 'Rögzítettem 1 tételt.' : ('Rögzítettem ' . intval($createdCount) . ' tételt.');
            $conversation['pending_field'] = null;
            $choices = array(
                'products' => array(),
                'jobs' => array()
            );
        } catch (Exception $ex) {
            $conversation['status'] = 'ACTIVE';
            $conversation['pending_field'] = 'add_more';
            $conversation['assistant_text'] = 'Nem tudtam rögzíteni: ' . $ex->getMessage();
        }
    }
    save_voice_conversation($db, $conversation);
    store_voice_conversation_turn($db, intval(get_value($conversation, 'id')), 'assistant', text(get_value($conversation, 'assistant_text')), array(
        'recognized' => voice_conversation_recognized_payload($conversation),
        'choices' => $choices
    ));
    return build_voice_conversation_response($db, $conversation, $choices);
}

function confirm_voice_conversation($db, $conversationId, $auth, $body)
{
    $conversation = load_voice_conversation($db, $conversationId, $auth);
    $missing = voice_conversation_missing_fields($conversation);
    if (!empty($missing)) {
        $choices = array(
            'products' => array(),
            'jobs' => array()
        );
        $conversation['status'] = 'ACTIVE';
        $conversation['pending_field'] = $missing[0];
        $conversation['assistant_text'] = voice_conversation_prompt($conversation, $choices);
        save_voice_conversation($db, $conversation);
        store_voice_conversation_turn($db, intval(get_value($conversation, 'id')), 'assistant', text(get_value($conversation, 'assistant_text')), array('event' => 'confirm_missing'));
        return build_voice_conversation_response($db, $conversation, $choices);
    }

    $reviewer = first_non_blank(array(text(get_value($auth, 'sub')), 'AI mobil'));
    try {
        voice_conversation_commit_current_item($conversation);
        $result = create_voice_items_from_conversation($db, $conversation, $reviewer, text(get_value($body, 'note')));
        $itemIds = get_value($result, 'item_ids');
        $createdCount = is_array($itemIds) ? count($itemIds) : 0;
        $itemId = $createdCount > 0 ? intval($itemIds[$createdCount - 1]) : null;
        $conversation['status'] = 'CONFIRMED';
        $conversation['created_voice_item_id'] = $itemId;
        $conversation['assistant_text'] = $createdCount <= 1 ? 'Rögzítettem 1 tételt.' : ('Rögzítettem ' . intval($createdCount) . ' tételt.');
        $conversation['pending_field'] = null;
        save_voice_conversation($db, $conversation);
        store_voice_conversation_turn($db, intval(get_value($conversation, 'id')), 'assistant', text(get_value($conversation, 'assistant_text')), array(
            'event' => 'confirmed',
            'created_voice_item_id' => $itemId
        ));
        return build_voice_conversation_response($db, $conversation, array(
            'products' => array(),
            'jobs' => array()
        ));
    } catch (Exception $ex) {
        $conversation['status'] = 'ACTIVE';
        $conversation['assistant_text'] = 'Nem tudtam rögzíteni a mozgást: ' . $ex->getMessage();
        save_voice_conversation($db, $conversation);
        store_voice_conversation_turn($db, intval(get_value($conversation, 'id')), 'assistant', text(get_value($conversation, 'assistant_text')), array('event' => 'confirm_failed'));
        return build_voice_conversation_response($db, $conversation, array(
            'products' => array(),
            'jobs' => array()
        ));
    }
}

function cancel_voice_conversation($db, $conversationId, $auth, $body)
{
    $conversation = load_voice_conversation($db, $conversationId, $auth);
    $conversation['status'] = 'CANCELLED';
    $conversation['pending_field'] = null;
    $conversation['assistant_text'] = 'A hangos anyagmozgatást megszakítottam.';
    if (text(get_value($body, 'note')) !== '') {
        $conversation['note'] = short_text(text(get_value($body, 'note')), 500);
    }
    save_voice_conversation($db, $conversation);
    store_voice_conversation_turn($db, intval(get_value($conversation, 'id')), 'assistant', text(get_value($conversation, 'assistant_text')), array('event' => 'cancelled'));
    return build_voice_conversation_response($db, $conversation, array(
        'products' => array(),
        'jobs' => array()
    ));
}

function load_voice_conversation($db, $conversationId, $auth)
{
    $stmt = $db->prepare("SELECT id, created_by, device_id, source_mode, status, movement_type, product_phrase, termek_id, termek_name,
        qty, unit, project_phrase, munka_id, munkanev, note, pending_field, assistant_text, last_user_text,
        pending_product_choices_json, pending_job_choices_json, recorded_items_json, created_voice_item_id
        FROM ai_voice_conversation WHERE id=? LIMIT 1");
    if (!$stmt) {
        throw new Exception('Beszelgetes lekerdezesi hiba.');
    }
    $stmt->bind_param('i', $conversationId);
    $stmt->execute();
    $result = $stmt->get_result();
    $row = $result ? $result->fetch_assoc() : null;
    $stmt->close();
    if (!$row) {
        throw new Exception('A beszelgetes nem talalhato.');
    }
    $authName = first_non_blank(array(text(get_value($auth, 'sub')), 'mobile'));
    if (text(get_value($row, 'created_by')) !== $authName) {
        throw new Exception('Ehhez a beszelgeteshez nincs jogosultsag.');
    }
    $row['id'] = intval($row['id']);
    $row['termek_id'] = nullable_int(get_value($row, 'termek_id'));
    $row['munka_id'] = nullable_int(get_value($row, 'munka_id'));
    $row['created_voice_item_id'] = nullable_int(get_value($row, 'created_voice_item_id'));
    $row['qty'] = nullable_float(get_value($row, 'qty'));
    $row['pending_product_choices'] = decode_choice_json(get_value($row, 'pending_product_choices_json'));
    $row['pending_job_choices'] = decode_choice_json(get_value($row, 'pending_job_choices_json'));
    $row['recorded_items'] = decode_choice_json(get_value($row, 'recorded_items_json'));
    return $row;
}

function save_voice_conversation($db, $conversation)
{
    $sql = "UPDATE ai_voice_conversation SET "
        . "status=" . sql_string($db, first_non_blank(array(text(get_value($conversation, 'status')), 'ACTIVE'))) . ","
        . "movement_type=" . sql_nullable_string($db, text(get_value($conversation, 'movement_type'))) . ","
        . "product_phrase=" . sql_nullable_string($db, text(get_value($conversation, 'product_phrase'))) . ","
        . "termek_id=" . sql_nullable_int(nullable_int(get_value($conversation, 'termek_id'))) . ","
        . "termek_name=" . sql_nullable_string($db, text(get_value($conversation, 'termek_name'))) . ","
        . "qty=" . (get_value($conversation, 'qty') === null ? 'NULL' : sql_float(get_value($conversation, 'qty'))) . ","
        . "unit=" . sql_nullable_string($db, text(get_value($conversation, 'unit'))) . ","
        . "project_phrase=" . sql_nullable_string($db, text(get_value($conversation, 'project_phrase'))) . ","
        . "munka_id=" . sql_nullable_int(nullable_int(get_value($conversation, 'munka_id'))) . ","
        . "munkanev=" . sql_nullable_string($db, text(get_value($conversation, 'munkanev'))) . ","
        . "note=" . sql_nullable_string($db, text(get_value($conversation, 'note'))) . ","
        . "pending_field=" . sql_nullable_string($db, text(get_value($conversation, 'pending_field'))) . ","
        . "assistant_text=" . sql_nullable_string($db, short_text(text(get_value($conversation, 'assistant_text')), 1000)) . ","
        . "last_user_text=" . sql_nullable_string($db, short_text(text(get_value($conversation, 'last_user_text')), 500)) . ","
        . "pending_product_choices_json=" . sql_nullable_string($db, encode_choice_json(get_value($conversation, 'pending_product_choices'))) . ","
        . "pending_job_choices_json=" . sql_nullable_string($db, encode_choice_json(get_value($conversation, 'pending_job_choices'))) . ","
        . "recorded_items_json=" . sql_nullable_string($db, encode_choice_json(get_value($conversation, 'recorded_items'))) . ","
        . "created_voice_item_id=" . sql_nullable_int(nullable_int(get_value($conversation, 'created_voice_item_id'))) . ","
        . "updated_at=NOW() "
        . "WHERE id=" . intval(get_value($conversation, 'id'));
    query_or_throw($db, $sql);
}

function store_voice_conversation_turn($db, $conversationId, $actor, $textValue, $payload)
{
    $payloadJson = !empty($payload)
        ? json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES)
        : null;
    $sql = "INSERT INTO ai_voice_conversation_turn(conversation_id, actor, turn_index, text, payload_json) VALUES("
        . intval($conversationId) . ","
        . sql_string($db, $actor) . ","
        . intval(next_voice_conversation_turn_index($db, $conversationId)) . ","
        . sql_nullable_string($db, short_text($textValue, 1000)) . ","
        . sql_nullable_string($db, $payloadJson)
        . ")";
    query_or_throw($db, $sql);
}

function next_voice_conversation_turn_index($db, $conversationId)
{
    $value = single_value_prepared($db, "SELECT IFNULL(MAX(turn_index), 0) AS max_turn FROM ai_voice_conversation_turn WHERE conversation_id=?", array(intval($conversationId)));
    return intval($value) + 1;
}

function build_voice_conversation_response($db, $conversation, $choices)
{
    $products = get_value($choices, 'products');
    if (empty($products)) {
        $products = get_value($conversation, 'pending_product_choices');
    }
    $jobs = get_value($choices, 'jobs');
    if (empty($jobs)) {
        $jobs = get_value($conversation, 'pending_job_choices');
    }
    $allowedUnits = array();
    if ($db) {
        $allowedUnits = voice_conversation_collect_allowed_units($db, nullable_int(get_value($conversation, 'termek_id')));
    }
    return array(
        'ok' => true,
        'conversation_id' => intval(get_value($conversation, 'id')),
        'status' => text(get_value($conversation, 'status')),
        'assistant_text' => text(get_value($conversation, 'assistant_text')),
        'recognized' => voice_conversation_recognized_payload($conversation),
        'missing_fields' => voice_conversation_missing_fields($conversation),
        'pending_field' => text(get_value($conversation, 'pending_field')),
        'allowed_units' => array_values($allowedUnits),
        'choices' => array(
            'products' => array_values($products ? $products : array()),
            'jobs' => array_values($jobs ? $jobs : array())
        ),
        'recorded_item_count' => intval(count(get_value($conversation, 'recorded_items'))),
        'ready_for_confirmation' => text(get_value($conversation, 'status')) === 'READY',
        'created_voice_item_id' => nullable_int(get_value($conversation, 'created_voice_item_id'))
    );
}

function voice_conversation_collect_allowed_units($db, $termekId)
{
    if ($termekId === null || intval($termekId) <= 0) {
        return array();
    }
    $tid = intval($termekId);
    $stmt = $db->prepare("SELECT egyseg, egyseg2 FROM termekek WHERE id=?");
    if (!$stmt) {
        return array();
    }
    $stmt->bind_param('i', $tid);
    $stmt->execute();
    $result = $stmt->get_result();
    $row = $result ? $result->fetch_assoc() : null;
    $stmt->close();
    if (!$row) {
        return array();
    }
    $units = array();
    foreach (array(get_value($row, 'egyseg'), get_value($row, 'egyseg2')) as $cell) {
        $u = trim(text($cell));
        if ($u === '' || strtolower($u) === 'null') {
            continue;
        }
        $mapped = voice_conversation_unit_alias($u);
        $final = ($mapped !== null && $mapped !== '') ? $mapped : strtolower($u);
        $exists = false;
        foreach ($units as $existing) {
            if (strcasecmp($existing, $final) === 0) {
                $exists = true;
                break;
            }
        }
        if (!$exists) {
            $units[] = $final;
        }
    }
    if (empty($units)) {
        return array('db');
    }
    return $units;
}

function voice_conversation_autofill_single_unit($db, &$conversation)
{
    if (text(get_value($conversation, 'unit')) !== '') {
        return;
    }
    $allowed = voice_conversation_collect_allowed_units($db, nullable_int(get_value($conversation, 'termek_id')));
    if (count($allowed) === 1) {
        $conversation['unit'] = $allowed[0];
    }
}

function voice_conversation_normalize_unit_for_product($db, &$conversation)
{
    $tid = nullable_int(get_value($conversation, 'termek_id'));
    if ($tid === null || $tid <= 0) {
        return;
    }
    $u = trim(text(get_value($conversation, 'unit')));
    if ($u === '') {
        return;
    }
    $allowed = voice_conversation_collect_allowed_units($db, $tid);
    if (empty($allowed)) {
        return;
    }
    foreach ($allowed as $a) {
        if (strcasecmp($u, $a) === 0) {
            $conversation['unit'] = $a;
            return;
        }
    }
    $conversation['unit'] = '';
}

function voice_conversation_recognized_payload($conversation)
{
    return array(
        'movement_type' => text(get_value($conversation, 'movement_type')),
        'product_phrase' => text(get_value($conversation, 'product_phrase')),
        'termek_id' => nullable_int(get_value($conversation, 'termek_id')),
        'termek_name' => text(get_value($conversation, 'termek_name')),
        'qty' => get_value($conversation, 'qty') === null ? null : default_float(get_value($conversation, 'qty'), 0.0),
        'unit' => text(get_value($conversation, 'unit')),
        'project_phrase' => text(get_value($conversation, 'project_phrase')),
        'munka_id' => nullable_int(get_value($conversation, 'munka_id')),
        'munkanev' => text(get_value($conversation, 'munkanev'))
    );
}

function voice_conversation_next_field($conversation)
{
    $missing = voice_conversation_missing_fields($conversation);
    if (empty($missing)) {
        return 'add_more';
    }
    return $missing[0];
}

function voice_conversation_snapshot_item($conversation)
{
    return array(
        'movement_type' => text(get_value($conversation, 'movement_type')),
        'product_phrase' => text(get_value($conversation, 'product_phrase')),
        'termek_id' => nullable_int(get_value($conversation, 'termek_id')),
        'termek_name' => text(get_value($conversation, 'termek_name')),
        'qty' => get_value($conversation, 'qty') === null ? null : default_float(get_value($conversation, 'qty'), 0.0),
        'unit' => text(get_value($conversation, 'unit')),
        'project_phrase' => text(get_value($conversation, 'project_phrase')),
        'munka_id' => nullable_int(get_value($conversation, 'munka_id')),
        'munkanev' => text(get_value($conversation, 'munkanev')),
        'raw_text' => voice_conversation_compact_summary($conversation)
    );
}

function voice_conversation_commit_current_item(&$conversation)
{
    if (!empty(voice_conversation_missing_fields($conversation))) {
        return;
    }
    $items = get_value($conversation, 'recorded_items');
    if (!is_array($items)) {
        $items = array();
    }
    $items[] = voice_conversation_snapshot_item($conversation);
    $conversation['recorded_items'] = $items;
}

function voice_conversation_prepare_next_item(&$conversation)
{
    $conversation['product_phrase'] = '';
    $conversation['termek_id'] = null;
    $conversation['termek_name'] = '';
    $conversation['qty'] = null;
    $conversation['unit'] = '';
    $conversation['pending_product_choices'] = array();
    $conversation['pending_job_choices'] = array();
    $conversation['created_voice_item_id'] = null;
}

function voice_conversation_apply_turn($db, &$conversation, $rawText)
{
    $normalized = normalize_text($rawText);
    $conversation['last_user_text'] = short_text($rawText, 500);
    $productChoices = array();
    $jobChoices = array();
    $pendingField = text(get_value($conversation, 'pending_field'));
    if ($pendingField === '') {
        $pendingField = voice_conversation_next_field($conversation);
    }

    $ordinalSelection = voice_conversation_apply_ordinal_selection($conversation, $normalized);
    if (!empty(get_value($ordinalSelection, 'product'))) {
        $selectedProduct = get_value($ordinalSelection, 'product');
        $conversation['termek_id'] = intval(get_value($selectedProduct, 'id'));
        $conversation['termek_name'] = text(get_value($selectedProduct, 'nev'));
        $conversation['product_phrase'] = text(get_value($selectedProduct, 'nev'));
    }
    if (!empty(get_value($ordinalSelection, 'job'))) {
        $selectedJob = get_value($ordinalSelection, 'job');
        $conversation['munka_id'] = intval(get_value($selectedJob, 'id'));
        $conversation['munkanev'] = text(get_value($selectedJob, 'munkanev'));
        $conversation['project_phrase'] = text(get_value($selectedJob, 'munkanev'));
    }

    if ($pendingField === 'add_more') {
        if (voice_conversation_is_affirmative($normalized)) {
            voice_conversation_commit_current_item($conversation);
            voice_conversation_prepare_next_item($conversation);
        } elseif (voice_conversation_is_negative($normalized)) {
            voice_conversation_commit_current_item($conversation);
            $conversation['_finalize_now'] = true;
        } else {
            $conversation['status'] = 'ACTIVE';
            $conversation['pending_field'] = 'add_more';
            $conversation['assistant_text'] = voice_conversation_prompt($conversation, array(
                'products' => array(),
                'jobs' => array()
            ));
            return array(
                'products' => array(),
                'jobs' => array()
            );
        }
    } else {
        switch ($pendingField) {
            case 'movement_type':
                $movement = voice_conversation_detect_movement($normalized);
                if ($movement === '' && ($normalized === 'ki' || $normalized === 'be')) {
                    $movement = 'KI';
                } elseif ($movement === '' && ($normalized === 'vissza' || $normalized === 'visszahozatal')) {
                    $movement = 'VISSZA';
                }
                if ($movement !== '') {
                    $conversation['movement_type'] = $movement;
                }
                break;
            case 'munka_id':
                if (nullable_int(get_value($conversation, 'munka_id')) === null) {
                    $jobData = resolve_voice_conversation_job($db, $conversation, $rawText);
                    if ($jobData['phrase'] !== '') {
                        $conversation['project_phrase'] = $jobData['phrase'];
                    }
                    if (!empty($jobData['match'])) {
                        $conversation['munka_id'] = intval(get_value($jobData['match'], 'id'));
                        $conversation['munkanev'] = text(get_value($jobData['match'], 'munkanev'));
                    }
                    $jobChoices = $jobData['choices'];
                }
                break;
            case 'termek_id':
                if (nullable_int(get_value($conversation, 'termek_id')) === null) {
                    $productData = resolve_voice_conversation_product($db, $conversation, $rawText);
                    if ($productData['phrase'] !== '') {
                        $conversation['product_phrase'] = $productData['phrase'];
                    }
                    if (!empty($productData['match'])) {
                        $conversation['termek_id'] = intval(get_value($productData['match'], 'id'));
                        $conversation['termek_name'] = text(get_value($productData['match'], 'nev'));
                    }
                    $productChoices = $productData['choices'];
                }
                break;
            case 'unit':
                $unit = voice_conversation_extract_unit_only($rawText);
                if ($unit !== null) {
                    $conversation['unit'] = $unit;
                }
                break;
            case 'qty':
                $quantity = voice_conversation_extract_quantity_and_unit($normalized);
                if ($quantity['qty'] !== null && $quantity['qty'] > 0) {
                    $conversation['qty'] = $quantity['qty'];
                }
                if (text(get_value($conversation, 'unit')) === '' && $quantity['unit'] !== null) {
                    $conversation['unit'] = $quantity['unit'];
                }
                break;
        }
    }

    voice_conversation_autofill_single_unit($db, $conversation);
    voice_conversation_normalize_unit_for_product($db, $conversation);

    if (!empty(get_value($conversation, '_finalize_now'))) {
        $conversation['status'] = 'ACTIVE';
        $conversation['pending_field'] = 'add_more';
        $conversation['pending_product_choices'] = array();
        $conversation['pending_job_choices'] = array();
        return array(
            'products' => array(),
            'jobs' => array()
        );
    }

    $missing = voice_conversation_missing_fields($conversation);
    if (empty($missing)) {
        $conversation['status'] = 'ACTIVE';
        $conversation['pending_field'] = 'add_more';
    } else {
        $conversation['status'] = 'ACTIVE';
        $conversation['pending_field'] = $missing[0];
    }
    $conversation['pending_product_choices'] = !empty($productChoices) ? normalize_choice_rows($productChoices, 'product') : array();
    $conversation['pending_job_choices'] = !empty($jobChoices) ? normalize_choice_rows($jobChoices, 'job') : array();
    $conversation['assistant_text'] = voice_conversation_prompt($conversation, array(
        'products' => $productChoices,
        'jobs' => $jobChoices
    ));

    return array(
        'products' => $productChoices,
        'jobs' => $jobChoices
    );
}

function resolve_voice_conversation_product($db, $conversation, $rawText)
{
    $query = voice_conversation_extract_product_phrase($rawText, $conversation);
    if ($query === '' && get_value($conversation, 'termek_id') === null) {
        $query = normalize_text($rawText);
    }
    if ($query === '') {
        return array('phrase' => '', 'match' => null, 'choices' => array());
    }
    $choices = ai_product_candidates($db, $query, 8);
    return array(
        'phrase' => $query,
        'match' => resolve_voice_conversation_candidate($choices, true),
        'choices' => $choices
    );
}

function resolve_voice_conversation_job($db, $conversation, $rawText)
{
    $query = voice_conversation_extract_project_phrase($rawText);
    if ($query === '') {
        if (nullable_int(get_value($conversation, 'munka_id')) !== null) {
            return array(
                'phrase' => text(get_value($conversation, 'project_phrase')),
                'match' => array(
                    'id' => intval(get_value($conversation, 'munka_id')),
                    'munkanev' => text(get_value($conversation, 'munkanev'))
                ),
                'choices' => array()
            );
        }
        $query = normalize_text($rawText);
    }
    if ($query === '') {
        return array('phrase' => '', 'match' => null, 'choices' => array());
    }
    $choices = ai_job_candidates($db, $query, 3);
    return array(
        'phrase' => $query,
        'match' => resolve_voice_conversation_job_candidate($query, $choices),
        'choices' => $choices
    );
}

function resolve_voice_conversation_candidate($choices, $looseProduct = false)
{
    if (empty($choices)) {
        return null;
    }
    $best = $choices[0];
    $bestConfidence = default_float(get_value($best, 'confidence'), 0.0);
    $secondConfidence = count($choices) > 1 ? default_float(get_value($choices[1], 'confidence'), 0.0) : 0.0;
    $high = $looseProduct ? 0.78 : 0.84;
    $mid = $looseProduct ? 0.58 : 0.66;
    $gap = $looseProduct ? 0.12 : 0.16;
    if ($bestConfidence >= $high) {
        return $best;
    }
    if ($bestConfidence >= $mid && ($secondConfidence <= 0.0 || ($bestConfidence - $secondConfidence) >= $gap)) {
        return $best;
    }
    return null;
}

function resolve_voice_conversation_job_candidate($query, $choices)
{
    if (empty($choices)) {
        return null;
    }
    $normalizedQuery = normalize_text($query);
    $best = $choices[0];
    $bestLabel = normalize_text(text(get_value($best, 'munkanev')) . ' ' . text(get_value($best, 'munkacime')));
    $bestConfidence = default_float(get_value($best, 'confidence'), 0.0);
    $secondConfidence = count($choices) > 1 ? default_float(get_value($choices[1], 'confidence'), 0.0) : 0.0;
    $tokens = tokenize($normalizedQuery);

    if ($normalizedQuery !== '' && ($bestLabel !== '' && (strpos($bestLabel, $normalizedQuery) !== false || strpos($normalizedQuery, normalize_text(text(get_value($best, 'munkanev')))) !== false))) {
        return $best;
    }

    if (!empty($tokens)) {
        $allTokensPresent = true;
        foreach ($tokens as $token) {
            if (strpos($bestLabel, $token) === false) {
                $allTokensPresent = false;
                break;
            }
        }
        if ($allTokensPresent && $bestConfidence >= 0.45) {
            return $best;
        }
    }

    if ($bestConfidence >= 0.58 && ($secondConfidence <= 0.0 || ($bestConfidence - $secondConfidence) >= 0.08)) {
        return $best;
    }

    return resolve_voice_conversation_candidate($choices);
}

function voice_conversation_missing_fields($conversation)
{
    $missing = array();
    if (text(get_value($conversation, 'movement_type')) === '') {
        $missing[] = 'movement_type';
    }
    if (nullable_int(get_value($conversation, 'munka_id')) === null) {
        $missing[] = 'munka_id';
    }
    if (nullable_int(get_value($conversation, 'termek_id')) === null) {
        $missing[] = 'termek_id';
    }
    if (text(get_value($conversation, 'unit')) === '') {
        $missing[] = 'unit';
    }
    if (get_value($conversation, 'qty') === null || default_float(get_value($conversation, 'qty'), 0.0) <= 0) {
        $missing[] = 'qty';
    }
    return $missing;
}

function voice_conversation_prompt($conversation, $choices)
{
    $question = '';
    switch (voice_conversation_next_field($conversation)) {
        case 'movement_type':
            $question = 'Irány? KI vagy VISSZA?';
            break;
        case 'munka_id':
            if (!empty(get_value($choices, 'jobs'))) {
                $question = 'Válassz a listából.';
            } else {
                $question = 'Projekt neve?';
            }
            break;
        case 'termek_id':
            if (!empty(get_value($choices, 'products'))) {
                $question = 'Válassz a listából.';
            } else {
                $question = 'Termék neve?';
            }
            break;
        case 'unit':
            $question = 'Mértékegység?';
            break;
        case 'qty':
            $question = 'Mennyiség?';
            break;
        case 'add_more':
            $question = 'Van még termék ehhez a szállításhoz?';
            break;
        default:
            $question = 'Mondd újra.';
            break;
    }
    return $question;
}

function voice_conversation_partial_summary($conversation)
{
    $parts = array();
    $movement = text(get_value($conversation, 'movement_type'));
    if ($movement !== '') {
        $parts[] = ($movement === 'VISSZA' ? 'visszahozatal' : 'kivitel');
    }
    if (get_value($conversation, 'qty') !== null && default_float(get_value($conversation, 'qty'), 0.0) > 0) {
        $parts[] = format_quantity(default_float(get_value($conversation, 'qty'), 0.0)) . ' ' . first_non_blank(array(text(get_value($conversation, 'unit')), 'db'));
    }
    if (text(get_value($conversation, 'termek_name')) !== '') {
        $parts[] = 'termék: ' . text(get_value($conversation, 'termek_name'));
    }
    if (text(get_value($conversation, 'munkanev')) !== '') {
        $parts[] = 'munka: ' . text(get_value($conversation, 'munkanev'));
    }
    if (empty($parts)) {
        return '';
    }
    return 'Eddig ezt értettem: ' . implode(', ', $parts) . '.';
}

function voice_conversation_compact_summary($conversation)
{
    $movementLabel = text(get_value($conversation, 'movement_type')) === 'VISSZA' ? 'projektről' : 'projektre';
    return first_non_blank(array(text(get_value($conversation, 'munkanev')), 'ismeretlen munka')) . ' ' . $movementLabel . ' '
        . format_quantity(default_float(get_value($conversation, 'qty'), 0.0)) . ' '
        . first_non_blank(array(text(get_value($conversation, 'unit')), 'db')) . ' '
        . first_non_blank(array(text(get_value($conversation, 'termek_name')), 'ismeretlen termék')) . ' '
        . (text(get_value($conversation, 'movement_type')) === 'VISSZA' ? 'visszahozatal' : 'kivitel');
}

function voice_conversation_choice_titles($rows, $key)
{
    $titles = array();
    $index = 1;
    foreach ($rows as $row) {
        $value = text(get_value($row, $key));
        if ($value !== '') {
            $titles[] = $index . '. ' . $value;
            $index++;
        }
    }
    return implode(', ', array_slice($titles, 0, 3));
}

function voice_conversation_apply_explicit_choice($db, &$conversation, $choiceType, $choiceId)
{
    $normalizedType = strtolower(text($choiceType));
    $id = nullable_int($choiceId);
    if ($id === null || $id <= 0) {
        return;
    }
    if ($normalizedType === 'product') {
        $product = product_data_by_id($db, $id);
        if ($product) {
            $conversation['termek_id'] = intval(get_value($product, 'id'));
            $conversation['termek_name'] = text(get_value($product, 'nev'));
            $conversation['product_phrase'] = text(get_value($product, 'nev'));
        }
        return;
    }
    if ($normalizedType === 'job') {
        $job = job_data_by_id($db, $id);
        if ($job) {
            $conversation['munka_id'] = intval(get_value($job, 'id'));
            $conversation['munkanev'] = text(get_value($job, 'munkanev'));
            $conversation['project_phrase'] = text(get_value($job, 'munkanev'));
        }
    }
}

function voice_conversation_apply_ordinal_selection($conversation, $normalized)
{
    $out = array(
        'product' => null,
        'job' => null
    );
    $index = voice_conversation_extract_choice_index($normalized);
    if ($index === null) {
        return $out;
    }
    $pendingField = text(get_value($conversation, 'pending_field'));
    if ($pendingField === 'termek_id') {
        $choices = get_value($conversation, 'pending_product_choices');
        if (!empty($choices) && isset($choices[$index])) {
            $out['product'] = $choices[$index];
        }
    }
    if ($pendingField === 'munka_id') {
        $choices = get_value($conversation, 'pending_job_choices');
        if (!empty($choices) && isset($choices[$index])) {
            $out['job'] = $choices[$index];
        }
    }
    return $out;
}

function voice_conversation_extract_choice_index($normalized)
{
    $clean = trim($normalized);
    if ($clean === '') {
        return null;
    }
    if (preg_match('/\b([1-9]|10)\b/', $clean, $matches)) {
        return intval($matches[1]) - 1;
    }
    $map = array(
        'elso' => 0,
        'egyik' => 0,
        'masodik' => 1,
        'masodikat' => 1,
        'harmadik' => 2,
        'harmadikat' => 2,
        'negyedik' => 3,
        'negyediket' => 3,
        'otodik' => 4,
        'otodiket' => 4,
        'hatodik' => 5,
        'hatodikat' => 5,
        'hetedik' => 6,
        'hetediket' => 6,
        'nyolcadik' => 7,
        'nyolcadikat' => 7,
        'kilencedik' => 8,
        'kilencediket' => 8,
        'tizedik' => 9,
        'tizediket' => 9
    );
    foreach ($map as $word => $index) {
        if (preg_match('/\b' . preg_quote($word, '/') . '\b/', $clean) === 1) {
            return $index;
        }
    }
    return null;
}

function normalize_choice_rows($rows, $kind)
{
    $out = array();
    foreach ($rows as $row) {
        if ($kind === 'product') {
            $out[] = array(
                'id' => intval(get_value($row, 'id')),
                'nev' => text(get_value($row, 'nev')),
                'egyseg' => text(get_value($row, 'egyseg')),
                'confidence' => default_float(get_value($row, 'confidence'), 0.0)
            );
        } else {
            $out[] = array(
                'id' => intval(get_value($row, 'id')),
                'munkanev' => text(get_value($row, 'munkanev')),
                'munkacime' => text(get_value($row, 'munkacime')),
                'confidence' => default_float(get_value($row, 'confidence'), 0.0)
            );
        }
    }
    return $out;
}

function encode_choice_json($rows)
{
    if (!is_array($rows) || empty($rows)) {
        return null;
    }
    return json_encode(array_values($rows), JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
}

function decode_choice_json($value)
{
    $raw = text($value);
    if ($raw === '') {
        return array();
    }
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : array();
}

function voice_conversation_detect_movement($normalized)
{
    if ($normalized === '') {
        return '';
    }
    if (strpos($normalized, 'vissza') !== false || strpos($normalized, 'visszahoz') !== false || strpos($normalized, 'projektrol') !== false || strpos($normalized, 'munkarol') !== false) {
        return 'VISSZA';
    }
    if (strpos($normalized, 'kivitel') !== false || strpos($normalized, 'kiad') !== false || strpos($normalized, 'kivittem') !== false || strpos($normalized, 'projektre') !== false || strpos($normalized, 'munkara') !== false || strpos($normalized, 'viszem') !== false) {
        return 'KI';
    }
    return '';
}

function voice_conversation_normalize_movement($value)
{
    $movement = strtoupper(text($value));
    if ($movement === 'KI' || $movement === 'VISSZA') {
        return $movement;
    }
    return '';
}

function voice_conversation_extract_quantity_and_unit($normalized)
{
    $out = array('qty' => null, 'unit' => null);
    if ($normalized === '') {
        return $out;
    }
    $pattern = '/\b(\d+(?:[\.,]\d+)?)\s*(db|darab|m|meter|kg|zsak|tekercs|doboz|csomag|lap|rud)?\b/i';
    if (preg_match($pattern, $normalized, $matches)) {
        $out['qty'] = default_float($matches[1], null);
        if (!empty($matches[2])) {
            $out['unit'] = voice_conversation_unit_alias($matches[2]);
        }
        return $out;
    }
    if (preg_match('/\begy\b/i', $normalized)) {
        $out['qty'] = 1.0;
        if (preg_match('/\begy\s+(db|darab|m|meter|kg|zsak|tekercs|doboz|csomag|lap|rud)\b/i', $normalized, $unitMatch)) {
            $out['unit'] = voice_conversation_unit_alias($unitMatch[1]);
        }
    }
    return $out;
}

function voice_conversation_unit_alias($value)
{
    $unit = strtolower(text($value));
    if ($unit === 'darab') {
        return 'db';
    }
    if ($unit === 'meter') {
        return 'm';
    }
    return $unit === '' ? null : $unit;
}

function voice_conversation_extract_unit_only($rawText)
{
    $normalized = normalize_text($rawText);
    if ($normalized === '') {
        return null;
    }
    $quantity = voice_conversation_extract_quantity_and_unit($normalized);
    if ($quantity['unit'] !== null) {
        return $quantity['unit'];
    }
    $allowed = array('db', 'darab', 'm', 'meter', 'kg', 'zsak', 'tekercs', 'doboz', 'csomag', 'lap', 'rud');
    $tokens = tokenize($normalized);
    if (count($tokens) === 1 && in_array($tokens[0], $allowed, true)) {
        return voice_conversation_unit_alias($tokens[0]);
    }
    return null;
}

function voice_conversation_extract_project_phrase($rawText)
{
    $normalized = normalize_text($rawText);
    if ($normalized === '') {
        return '';
    }
    if (preg_match('/(.+?)\s+projekt(?:re|rol|on|en)?\b/i', $normalized, $matches)) {
        return voice_conversation_tail_tokens($matches[1], 3);
    }
    if (preg_match('/(.+?)\s+munka(?:ra|rol|hoz)?\b/i', $normalized, $matches)) {
        return voice_conversation_tail_tokens($matches[1], 3);
    }
    if (preg_match('/\bprojekt(?:re|rol|on|en)?\s+(.+)$/i', $normalized, $matches)) {
        return voice_conversation_lead_tokens($matches[1], 4);
    }
    if (preg_match('/\bmunka(?:ra|rol|hoz)?\s+(.+)$/i', $normalized, $matches)) {
        return voice_conversation_lead_tokens($matches[1], 4);
    }
    return '';
}

function voice_strip_leading_quantity_tokens($normalized)
{
    $value = trim($normalized);
    if ($value === '') {
        return '';
    }
    $unit = 'db|darab|m|meter|kg|zsak|tekercs|doboz|csomag|lap|rud';
    $changed = true;
    while ($changed && $value !== '') {
        $changed = false;
        if (preg_match('/^\s*(\d+(?:[.,]\d+)?)\s*(' . $unit . ')?\b\s*/i', $value, $matches)) {
            $value = trim(substr($value, strlen($matches[0])));
            $changed = true;
            continue;
        }
        if (preg_match('/^\s*(' . $unit . ')\s+/i', $value, $matches)) {
            $value = trim(substr($value, strlen($matches[0])));
            $changed = true;
        }
    }
    return trim($value);
}

function voice_conversation_extract_product_phrase($rawText, $conversation)
{
    $normalized = normalize_text($rawText);
    if ($normalized === '') {
        return '';
    }
    $projectPhrase = normalize_text(text(get_value($conversation, 'project_phrase')));
    if ($projectPhrase !== '' && strpos($normalized, $projectPhrase) !== false) {
        $normalized = trim(str_replace($projectPhrase, ' ', $normalized));
    }
    $normalized = voice_strip_leading_quantity_tokens($normalized);
    $normalized = preg_replace('/\b(db|darab|m|meter|kg|zsak|tekercs|doboz|csomag|lap|rud)\b/', ' ', $normalized);
    $normalized = preg_replace('/\b(kivitel|kiad|kivittem|vissza|visszahozatal|visszahoz|projektre|projektrol|projekten|projekt|munkara|munkarol|munka|anyag|tortent|kerult|volt|lett)\b/', ' ', $normalized);
    $tokens = tokenize($normalized);
    if (empty($tokens)) {
        return '';
    }
    return implode(' ', array_slice($tokens, 0, 8));
}

function voice_conversation_can_update_product($normalized)
{
    if ($normalized === '') {
        return false;
    }
    if (voice_conversation_contains_project_intent($normalized)) {
        return false;
    }
    if (voice_conversation_is_affirmative($normalized) || voice_conversation_is_negative($normalized)) {
        return false;
    }
    return count(tokenize($normalized)) >= 2;
}

function voice_conversation_contains_project_intent($normalized)
{
    return $normalized !== '' && (
        strpos($normalized, 'projekt') !== false
        || strpos($normalized, 'munka') !== false
        || strpos($normalized, 'projektre') !== false
        || strpos($normalized, 'projektrol') !== false
        || strpos($normalized, 'munkara') !== false
        || strpos($normalized, 'munkarol') !== false
    );
}

function voice_conversation_is_affirmative($normalized)
{
    return in_array($normalized, array('igen', 'jo', 'rendben', 'mehet', 'rogzitsd', 'ok'), true);
}

function voice_conversation_is_negative($normalized)
{
    return in_array($normalized, array('nem', 'rossz', 'nem jo', 'ujra', 'javitas'), true);
}

function voice_conversation_is_cancel_text($normalized)
{
    return in_array($normalized, array('megse', 'mégse', 'stop', 'kilep', 'cancel', 'torles', 'torold'), true);
}

function voice_conversation_tail_tokens($value, $maxTokens)
{
    $tokens = tokenize($value);
    if (empty($tokens)) {
        return normalize_text($value);
    }
    return implode(' ', array_slice($tokens, max(0, count($tokens) - $maxTokens)));
}

function voice_conversation_lead_tokens($value, $maxTokens)
{
    $tokens = tokenize($value);
    if (empty($tokens)) {
        return normalize_text($value);
    }
    return implode(' ', array_slice($tokens, 0, $maxTokens));
}

function create_voice_item_from_snapshot($db, $snapshot, $conversation, $reviewer, $note, $batchId, $sourceSequence)
{
    $movementType = text(get_value($snapshot, 'movement_type'));
    $termekId = nullable_int(get_value($snapshot, 'termek_id'));
    $munkaId = nullable_int(get_value($snapshot, 'munka_id'));
    $qty = default_float(get_value($snapshot, 'qty'), 0.0);
    $unit = first_non_blank(array(text(get_value($snapshot, 'unit')), 'db'));
    $rawText = first_non_blank(array(text(get_value($snapshot, 'raw_text')), voice_conversation_compact_summary($snapshot)));
    $termekNev = ai_product_name_by_id($db, $termekId);
    $munkaNev = ai_job_name_by_id($db, $munkaId);
    $sourceMode = $batchId === null ? 'CONVERSATION' : 'CONVERSATION_BATCH';

    $sql = "INSERT INTO ai_voice_item(
        batch_id, source_mode, source_sequence, raw_text, movement_type, qty, unit, project_hint, device_id, speech_alternatives, speech_confidence,
        parsed_query, extracted_product_phrase, extracted_project_phrase, extracted_note, ai_source,
        matched_termek_id, matched_termek_nev, matched_munka_id, matched_munkanev, product_confidence, project_confidence, confidence,
        review_termek_id, review_termek_nev, review_munka_id, review_munkanev, review_qty, review_unit, status
    ) VALUES("
        . sql_nullable_int($batchId) . ","
        . sql_string($db, $sourceMode) . ","
        . sql_nullable_int($sourceSequence) . ","
        . sql_string($db, $rawText) . ","
        . sql_string($db, $movementType) . ","
        . sql_float($qty) . ","
        . sql_string($db, $unit) . ","
        . sql_nullable_string($db, text(get_value($snapshot, 'project_phrase'))) . ","
        . sql_nullable_string($db, text(get_value($conversation, 'device_id'))) . ","
        . "NULL,"
        . "1.0,"
        . sql_nullable_string($db, text(get_value($snapshot, 'product_phrase'))) . ","
        . sql_nullable_string($db, text(get_value($snapshot, 'product_phrase'))) . ","
        . sql_nullable_string($db, text(get_value($snapshot, 'project_phrase'))) . ","
        . sql_nullable_string($db, text(get_value($conversation, 'note'))) . ","
        . sql_string($db, 'conversation') . ","
        . sql_nullable_int($termekId) . ","
        . sql_nullable_string($db, $termekNev) . ","
        . sql_nullable_int($munkaId) . ","
        . sql_nullable_string($db, $munkaNev) . ","
        . "1.0,"
        . "1.0,"
        . "1.0,"
        . sql_nullable_int($termekId) . ","
        . sql_nullable_string($db, $termekNev) . ","
        . sql_nullable_int($munkaId) . ","
        . sql_nullable_string($db, $munkaNev) . ","
        . sql_float($qty) . ","
        . sql_string($db, $unit) . ","
        . sql_string($db, 'PENDING')
        . ")";
    query_or_throw($db, $sql);
    $itemId = intval($db->insert_id);

    ai_book_inventory($db, $termekId, $munkaId, $movementType, $qty, $unit, $reviewer);
    ai_learn_approved_item($db, array(
        'raw_text' => $rawText,
        'parsed_query' => text(get_value($snapshot, 'product_phrase')),
        'extracted_product_phrase' => text(get_value($snapshot, 'product_phrase')),
        'extracted_project_phrase' => text(get_value($snapshot, 'project_phrase')),
        'project_hint' => text(get_value($snapshot, 'project_phrase'))
    ), $termekId, $munkaId);

    $update = $db->prepare("UPDATE ai_voice_item SET status='APPROVED', review_note=?, reviewed_at=NOW(), reviewed_by=? WHERE id=?");
    if (!$update) {
        throw new Exception('Beszelgetes AI tetel zaro mentesi hiba.');
    }
    $safeNote = first_non_blank(array($note, text(get_value($conversation, 'note'))));
    $safeReviewer = first_non_blank(array($reviewer, 'AI mobil'));
    $update->bind_param('ssi', $safeNote, $safeReviewer, $itemId);
    $update->execute();
    $update->close();

    return $itemId;
}

function create_voice_items_from_conversation($db, $conversation, $reviewer, $note)
{
    $items = get_value($conversation, 'recorded_items');
    if (!is_array($items) || empty($items)) {
        $items = array(voice_conversation_snapshot_item($conversation));
    }

    $db->autocommit(false);
    try {
        $batchId = null;
        if (count($items) > 1) {
            $batchRawText = implode("\n", array_map('voice_conversation_compact_summary', $items));
            $sql = "INSERT INTO ai_voice_batch(raw_text, movement_type, project_hint, device_id, speech_alternatives, speech_confidence, extracted_project_phrase, extracted_note, ai_source, item_count, status)
                VALUES("
                . sql_string($db, $batchRawText) . ","
                . sql_string($db, text(get_value($conversation, 'movement_type'))) . ","
                . sql_nullable_string($db, text(get_value($conversation, 'project_phrase'))) . ","
                . sql_nullable_string($db, text(get_value($conversation, 'device_id'))) . ","
                . "NULL,"
                . "1.0,"
                . sql_nullable_string($db, text(get_value($conversation, 'project_phrase'))) . ","
                . sql_nullable_string($db, $note) . ","
                . sql_string($db, 'conversation') . ","
                . intval(count($items)) . ","
                . sql_string($db, 'PROCESSING')
                . ")";
            query_or_throw($db, $sql);
            $batchId = intval($db->insert_id);
        }

        $itemIds = array();
        $sequence = 1;
        foreach ($items as $snapshot) {
            $itemIds[] = create_voice_item_from_snapshot($db, $snapshot, $conversation, $reviewer, $note, $batchId, $batchId === null ? null : $sequence);
            $sequence++;
        }
        if ($batchId !== null) {
            query_ignore($db, "UPDATE ai_voice_batch SET status='DONE', item_count=" . intval(count($itemIds)) . " WHERE id=" . intval($batchId));
        }

        $db->commit();
        $db->autocommit(true);
        return array(
            'item_ids' => $itemIds,
            'batch_id' => $batchId
        );
    } catch (Exception $ex) {
        $db->rollback();
        $db->autocommit(true);
        throw $ex;
    }
}

function create_voice_item_from_conversation($db, $conversation, $reviewer, $note)
{
    $result = create_voice_items_from_conversation($db, $conversation, $reviewer, $note);
    $itemIds = get_value($result, 'item_ids');
    if (!is_array($itemIds) || empty($itemIds)) {
        throw new Exception('Nem jott letre AI tetel.');
    }
    return intval($itemIds[count($itemIds) - 1]);
}

function ai_book_inventory($db, $termekId, $munkaId, $movementType, $qty, $unit, $reviewer)
{
    $termekNev = ai_product_name_by_id($db, $termekId);
    if ($termekNev === '') {
        throw new Exception('Hiányzó termék név az AI könyveléshez.');
    }

    $normalizedMovement = strtoupper(text($movementType));
    if ($normalizedMovement !== 'KI' && $normalizedMovement !== 'VISSZA' && $normalizedMovement !== 'BE') {
        throw new Exception('Nem tamogatott AI mozgastipus.');
    }

    if ($normalizedMovement === 'BE') {
        $tipus = 1;
    } elseif ($normalizedMovement === 'VISSZA') {
        $tipus = 3;
    } else {
        $tipus = 2;
    }
    $tid = next_tid($db, $tipus);
    $defaultUnit = first_non_blank(array(single_value($db, "SELECT egyseg FROM termekek WHERE id=" . intval($termekId)), 'db'));
    $usedUnit = first_non_blank(array($unit, $defaultUnit));
    $atvalto = default_float(single_value($db, "SELECT atvalto FROM termekek WHERE id=" . intval($termekId)), 1.0);
    if ($atvalto <= 0) {
        $atvalto = 1.0;
    }
    $quantityForInventory = $usedUnit === $defaultUnit ? $qty : ($qty / $atvalto);
    if ($quantityForInventory <= 0) {
        throw new Exception('A mennyiseg nem lehet nulla vagy negativ.');
    }

    $stmt = $db->prepare("SELECT id, beszallito, mennyiseg FROM leltar WHERE termek_nev=? ORDER BY mennyiseg DESC, id ASC LIMIT 1");
    if (!$stmt) {
        throw new Exception('Leltár lekérdezési hiba.');
    }
    $stmt->bind_param('s', $termekNev);
    $stmt->execute();
    $result = $stmt->get_result();
    $leltarRow = $result ? $result->fetch_assoc() : null;
    $stmt->close();

    $leltarId = $leltarRow ? intval($leltarRow['id']) : 0;
    $beszId = $leltarRow && text($leltarRow['beszallito']) !== '' ? text($leltarRow['beszallito']) : '1';
    $leltarQty = $leltarRow ? default_float($leltarRow['mennyiseg'], 0.0) : 0.0;
    $osszesQty = default_float(single_value_prepared($db, "SELECT IFNULL(SUM(mennyiseg), 0) AS ossz FROM leltar WHERE termek_nev=?", array($termekNev)), 0.0);

    if ($normalizedMovement === 'KI' && $osszesQty + 0.0001 < $quantityForInventory) {
        throw new Exception('Nincs eleg keszlet a kivitelhez.');
    }
    if ($normalizedMovement === 'VISSZA') {
        $outstandingQty = ai_outstanding_project_quantity($db, $termekNev, $munkaId, $defaultUnit, $atvalto);
        if ($outstandingQty + 0.0001 < $quantityForInventory) {
            throw new Exception('Tobb visszahozatal erkezett volna, mint amennyi a projekten kint van.');
        }
        if ($leltarId <= 0) {
            $resolvedSupplierId = ai_resolve_return_supplier_id($db, $termekNev, $munkaId);
            if ($resolvedSupplierId !== null) {
                $beszId = strval($resolvedSupplierId);
            }
        }
    }
    $beszNev = first_non_blank(array(single_value($db, "SELECT Nev FROM beszallitok WHERE id='" . $db->real_escape_string($beszId) . "'"), 'AI bemondás'));

    $priceStmt = $db->prepare("SELECT IFNULL(netto_ar,0) AS netto_ar, IFNULL(brutto_ar,0) AS brutto_ar FROM termek_arak WHERE termekid=? ORDER BY id DESC LIMIT 1");
    if (!$priceStmt) {
        throw new Exception('Termékár lekérdezési hiba.');
    }
    $priceStmt->bind_param('i', $termekId);
    $priceStmt->execute();
    $priceResult = $priceStmt->get_result();
    $priceRow = $priceResult ? $priceResult->fetch_assoc() : null;
    $priceStmt->close();
    $netto = $priceRow ? default_float($priceRow['netto_ar'], 0.0) : 0.0;
    $brutto = $priceRow ? default_float($priceRow['brutto_ar'], 0.0) : 0.0;
    $afa = intval(default_float(single_value_prepared($db, "SELECT ertek FROM beallitasok WHERE megnevezes='Afa' LIMIT 1", array()), 27));

    $today = date('Y-m-d');
    $feltolto = first_non_blank(array($reviewer, 'AI mobil'));
    $insert = $db->prepare("INSERT INTO raktar_tortenet(Tid, beszallito, datum, termekNev, egyseg, mennyiseg, netto_ar, brutto_ar, ossz_netto, ossz_brutto, elotteLeltar, afa, munka, szall_kolt, tipus, feltolto)
        VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)");
    if (!$insert) {
        throw new Exception('Raktár történet mentési hiba.');
    }
    $osszNetto = $netto * $qty;
    $osszBrutto = $brutto * $qty;
    $szallKolt = 0.0;
    $insert->bind_param('issssdddddiiddis', $tid, $beszNev, $today, $termekNev, $usedUnit, $qty, $netto, $brutto, $osszNetto, $osszBrutto, $osszesQty, $afa, $munkaId, $szallKolt, $tipus, $feltolto);
    $insert->execute();
    $insert->close();

    if ($leltarId <= 0) {
        $insertLeltar = $db->prepare("INSERT INTO leltar(termek_nev, mennyiseg, beszallito) VALUES(?,?,?)");
        if (!$insertLeltar) {
            throw new Exception('Leltár létrehozási hiba.');
        }
        $startQty = ($normalizedMovement === 'BE' || $normalizedMovement === 'VISSZA') ? $quantityForInventory : 0.0;
        if ($normalizedMovement === 'KI') {
            throw new Exception('A termekhez nincs leltar sor, ezert a kivitel nem konyvelheto.');
        }
        $insertLeltar->bind_param('sds', $termekNev, $startQty, $beszId);
        $insertLeltar->execute();
        $leltarId = intval($db->insert_id);
        $insertLeltar->close();
        $leltarQty = $startQty;
    }

    $newQty = ($normalizedMovement === 'BE' || $normalizedMovement === 'VISSZA')
        ? $leltarQty + $quantityForInventory
        : $leltarQty - $quantityForInventory;
    if ($newQty < -0.0001) {
        throw new Exception('A konyveles negativ leltart eredmenyezne.');
    }
    $update = $db->prepare("UPDATE leltar SET mennyiseg=? WHERE id=?");
    if (!$update) {
        throw new Exception('Leltár frissítési hiba.');
    }
    $update->bind_param('di', $newQty, $leltarId);
    $update->execute();
    $update->close();
}

function ai_outstanding_project_quantity($db, $termekNev, $munkaId, $defaultUnit, $atvalto)
{
    $stmt = $db->prepare("SELECT tipus, mennyiseg, egyseg FROM raktar_tortenet WHERE termekNev=? AND munka=? AND tipus IN (2,3)");
    if (!$stmt) {
        throw new Exception('Projekt kintlevo mennyiseg lekerdezesi hiba.');
    }
    $stmt->bind_param('si', $termekNev, $munkaId);
    $stmt->execute();
    $result = $stmt->get_result();
    $sum = 0.0;
    while ($result && ($row = $result->fetch_assoc())) {
        $rowQty = default_float(get_value($row, 'mennyiseg'), 0.0);
        $rowUnit = first_non_blank(array(text(get_value($row, 'egyseg')), $defaultUnit));
        $converted = $rowUnit === $defaultUnit ? $rowQty : ($rowQty / max(1.0, $atvalto));
        if (intval(get_value($row, 'tipus')) === 2) {
            $sum += $converted;
        } else {
            $sum -= $converted;
        }
    }
    $stmt->close();
    return max(0.0, $sum);
}

function ai_resolve_return_supplier_id($db, $termekNev, $munkaId)
{
    $stmt = $db->prepare("SELECT beszallito FROM raktar_tortenet WHERE termekNev=? AND munka=? AND tipus=2 ORDER BY datum DESC, id DESC LIMIT 1");
    if (!$stmt) {
        return null;
    }
    $stmt->bind_param('si', $termekNev, $munkaId);
    $stmt->execute();
    $result = $stmt->get_result();
    $row = $result ? $result->fetch_assoc() : null;
    $stmt->close();
    $supplierName = $row ? text(get_value($row, 'beszallito')) : '';
    if ($supplierName === '') {
        return null;
    }
    return nullable_int(single_value_prepared($db, "SELECT id FROM beszallitok WHERE LOWER(Nev)=LOWER(?) LIMIT 1", array($supplierName)));
}

function ai_learn_approved_item($db, $row, $termekId, $munkaId)
{
    $rawText = text(get_value($row, 'raw_text'));
    if ($termekId) {
        $aliases = alias_texts(array(text(get_value($row, 'extracted_product_phrase')), text(get_value($row, 'parsed_query'))));
        foreach ($aliases as $alias) {
            ai_learn_product_alias($db, $alias, $termekId, $rawText);
        }
    }
    if ($munkaId) {
        $aliases = alias_texts(array(text(get_value($row, 'extracted_project_phrase')), text(get_value($row, 'project_hint'))));
        foreach ($aliases as $alias) {
            ai_learn_job_alias($db, $alias, $munkaId, $rawText);
        }
    }
}

function ai_learn_product_alias($db, $aliasText, $termekId, $sourceText)
{
    $cleanAlias = short_text($aliasText, 255);
    $normalizedAlias = normalize_text($cleanAlias);
    if ($normalizedAlias === '' || strlen($normalizedAlias) < 3) {
        return;
    }
    $stmt = $db->prepare("INSERT INTO ai_termek_alias(normalized_alias, alias_text, termek_id, hit_count, last_used_at, last_source_text)
        VALUES(?,?,?,1,NOW(),?)
        ON DUPLICATE KEY UPDATE hit_count=hit_count+1, last_used_at=NOW(), alias_text=VALUES(alias_text), last_source_text=VALUES(last_source_text)");
    if (!$stmt) {
        return;
    }
    $source = short_text($sourceText, 500);
    $stmt->bind_param('ssis', $normalizedAlias, $cleanAlias, $termekId, $source);
    $stmt->execute();
    $stmt->close();
}

function ai_learn_job_alias($db, $aliasText, $jobId, $sourceText)
{
    $cleanAlias = short_text($aliasText, 255);
    $normalizedAlias = normalize_text($cleanAlias);
    if ($normalizedAlias === '' || strlen($normalizedAlias) < 3) {
        return;
    }
    $stmt = $db->prepare("INSERT INTO ai_munka_alias(normalized_alias, alias_text, munka_id, hit_count, last_used_at, last_source_text)
        VALUES(?,?,?,1,NOW(),?)
        ON DUPLICATE KEY UPDATE hit_count=hit_count+1, last_used_at=NOW(), alias_text=VALUES(alias_text), last_source_text=VALUES(last_source_text)");
    if (!$stmt) {
        return;
    }
    $source = short_text($sourceText, 500);
    $stmt->bind_param('ssis', $normalizedAlias, $cleanAlias, $jobId, $source);
    $stmt->execute();
    $stmt->close();
}

function ai_product_meaningful_tokens($tokens)
{
    $out = array();
    foreach ($tokens as $t) {
        if (strlen($t) < 2 || weak_signal_token($t) || is_stopword($t)) {
            continue;
        }
        $out[] = $t;
    }
    return $out;
}

function ai_product_candidates_result($db, $tokens)
{
    $meaningful = ai_product_meaningful_tokens($tokens);
    if (count($meaningful) >= 2) {
        $first = $db->real_escape_string($meaningful[0]);
        $second = $db->real_escape_string($meaningful[1]);
        $sql = "SELECT id, nev, egyseg, IFNULL(atvalto, 1) AS atvalto FROM termekek WHERE nev LIKE '%" . $first . "%' AND nev LIKE '%" . $second . "%' ORDER BY nev ASC LIMIT 500";
        $result = $db->query($sql);
        if ($result && $result->num_rows > 0) {
            return $result;
        }
        if ($result) {
            $result->close();
        }
        $orSql = "SELECT id, nev, egyseg, IFNULL(atvalto, 1) AS atvalto FROM termekek WHERE nev LIKE '%" . $first . "%' OR nev LIKE '%" . $second . "%' ORDER BY nev ASC LIMIT 500";
        $result = $db->query($orSql);
        if ($result && $result->num_rows >= 499) {
            $result->close();
            return $db->query("SELECT id, nev, egyseg, IFNULL(atvalto, 1) AS atvalto FROM termekek ORDER BY nev ASC");
        }
        if ($result && $result->num_rows > 0) {
            return $result;
        }
        if ($result) {
            $result->close();
        }
    }
    if (count($meaningful) >= 1 && strlen($meaningful[0]) >= 2) {
        $escaped = $db->real_escape_string($meaningful[0]);
        $sql = "SELECT id, nev, egyseg, IFNULL(atvalto, 1) AS atvalto FROM termekek WHERE nev LIKE '%" . $escaped . "%' ORDER BY nev ASC LIMIT 500";
        $result = $db->query($sql);
        if ($result && $result->num_rows >= 499) {
            $result->close();
            return $db->query("SELECT id, nev, egyseg, IFNULL(atvalto, 1) AS atvalto FROM termekek ORDER BY nev ASC");
        }
        if ($result && $result->num_rows > 0) {
            return $result;
        }
        if ($result) {
            $result->close();
        }
    }
    return $db->query("SELECT id, nev, egyseg, IFNULL(atvalto, 1) AS atvalto FROM termekek ORDER BY nev ASC");
}

function ai_product_candidates($db, $query, $limit)
{
    $normalizedQuery = normalize_text($query);
    if ($normalizedQuery === '') {
        return array();
    }
    $tokens = tokenize($normalizedQuery);
    if (empty($tokens)) {
        $tokens[] = $normalizedQuery;
    }

    $result = ai_product_candidates_result($db, $tokens);
    if (!$result) {
        throw new Exception('Termékjelölt lekérdezési hiba.');
    }
    $rows = array();
    while ($row = $result->fetch_assoc()) {
        $candidate = normalize_text($row['nev']);
        $score = score_candidate($normalizedQuery, $tokens, $candidate);
        if ($score <= 0.0) {
            continue;
        }
        $rows[] = array(
            'id' => intval($row['id']),
            'nev' => $row['nev'],
            'egyseg' => $row['egyseg'],
            'atvalto' => default_float($row['atvalto'], 1.0),
            'confidence' => confidence_from_score($score, count($tokens))
        );
    }
    $result->close();
    merge_learned_product_candidates($db, $rows, $query);
    usort($rows, 'compare_confidence');
    return array_slice($rows, 0, max(1, intval($limit)));
}

function ai_job_candidates($db, $query, $limit)
{
    $normalizedQuery = normalize_text($query);
    if ($normalizedQuery === '') {
        return array();
    }
    $tokens = tokenize($normalizedQuery);
    if (empty($tokens)) {
        $tokens[] = $normalizedQuery;
    }

    $result = $db->query("SELECT id, munkanev, munkacime FROM munkak WHERE allapot='2' ORDER BY munkanev ASC");
    if (!$result) {
        throw new Exception('Munkajelölt lekérdezési hiba.');
    }
    $rows = array();
    while ($row = $result->fetch_assoc()) {
        $candidateLabel = trim(text($row['munkanev']) . ' ' . text($row['munkacime']));
        $score = score_candidate($normalizedQuery, $tokens, normalize_text($candidateLabel));
        if ($score <= 0.0) {
            continue;
        }
        $rows[] = array(
            'id' => intval($row['id']),
            'munkanev' => $row['munkanev'],
            'munkacime' => $row['munkacime'],
            'confidence' => confidence_from_score($score, count($tokens))
        );
    }
    $result->close();
    merge_learned_job_candidates($db, $rows, $query);
    usort($rows, 'compare_confidence');
    return array_slice($rows, 0, max(1, intval($limit)));
}

function ai_best_product($db, $query)
{
    $out = array(
        'termek_id' => null,
        'termek_nev' => null,
        'termek_egyseg' => null,
        'confidence' => 0.0
    );
    $rows = ai_product_candidates($db, $query, 1);
    if (!empty($rows)) {
        $best = $rows[0];
        $out['termek_id'] = intval($best['id']);
        $out['termek_nev'] = text($best['nev']);
        $out['termek_egyseg'] = text($best['egyseg']);
        $out['confidence'] = default_float($best['confidence'], 0.0);
    }
    return $out;
}

function ai_best_job($db, $query)
{
    $out = array(
        'munka_id' => null,
        'munkanev' => null,
        'confidence' => 0.0
    );
    $rows = ai_job_candidates($db, $query, 1);
    if (!empty($rows)) {
        $best = $rows[0];
        $out['munka_id'] = intval($best['id']);
        $out['munkanev'] = text($best['munkanev']);
        $out['confidence'] = default_float($best['confidence'], 0.0);
    }
    return $out;
}

function merge_learned_product_candidates($db, &$rows, $query)
{
    $byId = array();
    foreach ($rows as $index => $row) {
        $byId[intval($row['id'])] = $index;
    }
    foreach (learned_product_candidates($db, $query, 8) as $learned) {
        $id = intval($learned['id']);
        if ($id <= 0) {
            continue;
        }
        if (isset($byId[$id])) {
            $existingIndex = $byId[$id];
            $rows[$existingIndex]['confidence'] = max(default_float($rows[$existingIndex]['confidence'], 0.0), default_float($learned['confidence'], 0.0));
            $rows[$existingIndex]['learned_alias'] = $learned['learned_alias'];
            $rows[$existingIndex]['learned_hits'] = $learned['learned_hits'];
            continue;
        }
        $termek = product_data_by_id($db, $id);
        if (!$termek) {
            continue;
        }
        $termek['confidence'] = default_float($learned['confidence'], 0.0);
        $termek['learned_alias'] = $learned['learned_alias'];
        $termek['learned_hits'] = $learned['learned_hits'];
        $rows[] = $termek;
        $byId[$id] = count($rows) - 1;
    }
}

function merge_learned_job_candidates($db, &$rows, $query)
{
    $byId = array();
    foreach ($rows as $index => $row) {
        $byId[intval($row['id'])] = $index;
    }
    foreach (learned_job_candidates($db, $query, 8) as $learned) {
        $id = intval($learned['id']);
        if ($id <= 0) {
            continue;
        }
        if (isset($byId[$id])) {
            $existingIndex = $byId[$id];
            $rows[$existingIndex]['confidence'] = max(default_float($rows[$existingIndex]['confidence'], 0.0), default_float($learned['confidence'], 0.0));
            $rows[$existingIndex]['learned_alias'] = $learned['learned_alias'];
            $rows[$existingIndex]['learned_hits'] = $learned['learned_hits'];
            continue;
        }
        $job = job_data_by_id($db, $id);
        if (!$job) {
            continue;
        }
        $job['confidence'] = default_float($learned['confidence'], 0.0);
        $job['learned_alias'] = $learned['learned_alias'];
        $job['learned_hits'] = $learned['learned_hits'];
        $rows[] = $job;
        $byId[$id] = count($rows) - 1;
    }
}

function learned_product_candidates($db, $query, $limit)
{
    $normalizedQuery = normalize_text($query);
    if ($normalizedQuery === '') {
        return array();
    }
    $tokens = tokenize($normalizedQuery);
    if (empty($tokens)) {
        $tokens[] = $normalizedQuery;
    }
    $result = $db->query("SELECT normalized_alias, alias_text, termek_id, hit_count FROM ai_termek_alias ORDER BY hit_count DESC, last_used_at DESC");
    if (!$result) {
        return array();
    }
    $bestById = array();
    while ($row = $result->fetch_assoc()) {
        $normalizedAlias = text($row['normalized_alias']);
        if ($normalizedAlias === '') {
            continue;
        }
        $score = score_candidate($normalizedQuery, $tokens, $normalizedAlias);
        if ($score <= 0.0 && strpos($normalizedQuery, $normalizedAlias) === false && strpos($normalizedAlias, $normalizedQuery) === false) {
            continue;
        }
        $id = intval($row['termek_id']);
        $hits = max(1, intval($row['hit_count']));
        $weightedScore = $score + min(3.0, $hits * 0.6);
        $confidence = max(confidence_from_score($weightedScore, max(1, count($tokens))), min(0.98, 0.58 + $hits * 0.08));
        if (!isset($bestById[$id]) || default_float($bestById[$id]['confidence'], 0.0) < $confidence) {
            $bestById[$id] = array(
                'id' => $id,
                'confidence' => $confidence,
                'learned_alias' => $row['alias_text'],
                'learned_hits' => $hits
            );
        }
    }
    $result->close();
    $rows = array_values($bestById);
    usort($rows, 'compare_confidence');
    return array_slice($rows, 0, max(1, intval($limit)));
}

function learned_job_candidates($db, $query, $limit)
{
    $normalizedQuery = normalize_text($query);
    if ($normalizedQuery === '') {
        return array();
    }
    $tokens = tokenize($normalizedQuery);
    if (empty($tokens)) {
        $tokens[] = $normalizedQuery;
    }
    $result = $db->query("SELECT normalized_alias, alias_text, munka_id, hit_count FROM ai_munka_alias ORDER BY hit_count DESC, last_used_at DESC");
    if (!$result) {
        return array();
    }
    $bestById = array();
    while ($row = $result->fetch_assoc()) {
        $normalizedAlias = text($row['normalized_alias']);
        if ($normalizedAlias === '') {
            continue;
        }
        $score = score_candidate($normalizedQuery, $tokens, $normalizedAlias);
        if ($score <= 0.0 && strpos($normalizedQuery, $normalizedAlias) === false && strpos($normalizedAlias, $normalizedQuery) === false) {
            continue;
        }
        $id = intval($row['munka_id']);
        $hits = max(1, intval($row['hit_count']));
        $weightedScore = $score + min(3.0, $hits * 0.6);
        $confidence = max(confidence_from_score($weightedScore, max(1, count($tokens))), min(0.98, 0.58 + $hits * 0.08));
        if (!isset($bestById[$id]) || default_float($bestById[$id]['confidence'], 0.0) < $confidence) {
            $bestById[$id] = array(
                'id' => $id,
                'confidence' => $confidence,
                'learned_alias' => $row['alias_text'],
                'learned_hits' => $hits
            );
        }
    }
    $result->close();
    $rows = array_values($bestById);
    usort($rows, 'compare_confidence');
    return array_slice($rows, 0, max(1, intval($limit)));
}

function product_data_by_id($db, $id)
{
    $stmt = $db->prepare("SELECT id, nev, egyseg, egyseg2, IFNULL(atvalto, 1) AS atvalto FROM termekek WHERE id=?");
    if (!$stmt) {
        return null;
    }
    $stmt->bind_param('i', $id);
    $stmt->execute();
    $result = $stmt->get_result();
    $row = $result ? $result->fetch_assoc() : null;
    $stmt->close();
    if (!$row) {
        return null;
    }
    return array(
        'id' => intval($row['id']),
        'nev' => $row['nev'],
        'egyseg' => $row['egyseg'],
        'egyseg2' => get_value($row, 'egyseg2'),
        'atvalto' => default_float($row['atvalto'], 1.0)
    );
}

function job_data_by_id($db, $id)
{
    $stmt = $db->prepare("SELECT id, munkanev, munkacime FROM munkak WHERE id=?");
    if (!$stmt) {
        return null;
    }
    $stmt->bind_param('i', $id);
    $stmt->execute();
    $result = $stmt->get_result();
    $row = $result ? $result->fetch_assoc() : null;
    $stmt->close();
    if (!$row) {
        return null;
    }
    return array(
        'id' => intval($row['id']),
        'munkanev' => $row['munkanev'],
        'munkacime' => $row['munkacime']
    );
}

function parse_voice_item($rawText, $movementType, $qty, $unit)
{
    $textValue = text($rawText);
    $normalized = normalize_text($textValue);
    $movement = strtoupper(first_non_blank(array($movementType, 'KI')));
    $safeUnit = first_non_blank(array($unit, 'db'));
    $safeQty = $qty !== null && $qty > 0 ? floatval($qty) : 1.0;

    if (strpos($normalized, 'bevet') !== false || strpos($normalized, 'bevitel') !== false || strpos($normalized, 'bejovo') !== false) {
        $movement = 'BE';
    } elseif (strpos($normalized, 'kiad') !== false || strpos($normalized, 'kivitel') !== false || strpos($normalized, 'kimen') !== false) {
        $movement = 'KI';
    }

    if (preg_match('/(\d+(?:[\.,]\d+)?)\s*(db|m|kg|zsak|tekercs)?/i', $normalized, $matches)) {
        $safeQty = default_float($matches[1], $safeQty);
        if (!empty($matches[2])) {
            $safeUnit = strtolower($matches[2]);
        }
    }

    return array(
        'query' => $normalized,
        'movement' => $movement,
        'qty' => $safeQty,
        'unit' => $safeUnit
    );
}

function normalize_text($value)
{
    $clean = trim(text($value));
    if ($clean === '') {
        return '';
    }
    $trans = @iconv('UTF-8', 'ASCII//TRANSLIT//IGNORE', $clean);
    if ($trans !== false) {
        $clean = $trans;
    }
    $clean = strtolower($clean);
    $clean = preg_replace('/[^a-z0-9\s\.\-]/', ' ', $clean);
    $clean = preg_replace('/\s+/', ' ', $clean);
    return trim($clean);
}

function tokenize($value)
{
    $tokens = array();
    $normalized = normalize_text($value);
    if ($normalized === '') {
        return $tokens;
    }
    foreach (preg_split('/\s+/', $normalized) as $token) {
        if ($token === '' || is_stopword($token)) {
            continue;
        }
        if (strlen($token) < 2) {
            continue;
        }
        $tokens[] = $token;
    }
    return $tokens;
}

function is_stopword($token)
{
    static $stopwords = array(
        'a', 'az', 'egy', 'es', 'meg', 'ki', 'be', 'ra', 'le', 'db', 'm', 'kg', 'zsak', 'tekercs',
        'projekt', 'munka', 'anyag', 'termek', 'nekem', 'nekunk', 'hozza', 'ami', 'kell', 'kellene',
        'volna', 'ilyen', 'olyan', 'ilyesmi', 'szoval', 'tehat', 'most', 'itt', 'ott',
        'nektek', 'nekik', 'neked', 'valami', 'valamelyik'
    );
    return in_array($token, $stopwords, true);
}

function token_forms($token)
{
    $forms = array();
    $normalized = normalize_text($token);
    if ($normalized === '') {
        return $forms;
    }
    $forms[$normalized] = true;
    $suffixes = array(
        'kent', 'nak', 'nek', 'val', 'vel', 'rol', 'bol', 'tol',
        'ban', 'ben', 'hoz', 'hez', 'oz', 'ez', 'ra', 're', 'ba', 'be',
        'ig', 'on', 'en', 'an', 'at', 'et', 'ot', 't'
    );
    foreach ($suffixes as $suffix) {
        if (strlen($normalized) - strlen($suffix) < 4) {
            continue;
        }
        if (substr($normalized, -strlen($suffix)) === $suffix) {
            $forms[substr($normalized, 0, strlen($normalized) - strlen($suffix))] = true;
        }
    }
    return array_keys($forms);
}

function weak_signal_token($token)
{
    static $weak = array('normal', 'altalanos', 'sima', 'direkt', 'feher', 'zold', 'kek', 'piros', 'fem', 'fa');
    return in_array($token, $weak, true);
}

function candidate_token_fuzzy_match($candidateWord, $token)
{
    if ($candidateWord === '' || $token === '') {
        return false;
    }
    if (strlen($token) < 4 || strlen($candidateWord) < 3) {
        return false;
    }
    if (strlen($token) > 80 || strlen($candidateWord) > 80) {
        return false;
    }
    $maxDist = strlen($token) <= 6 ? 1 : 2;
    $distance = levenshtein($token, $candidateWord);
    if ($distance !== -1 && $distance <= $maxDist) {
        return true;
    }
    if (strlen($token) >= 5 && strpos($candidateWord, $token) === 0) {
        return true;
    }
    if (strlen($candidateWord) >= 5 && strpos($token, $candidateWord) === 0) {
        return true;
    }
    return false;
}

function candidate_matches_token($candidate, $token)
{
    foreach (token_forms($token) as $form) {
        if ($form !== '' && strpos($candidate, $form) !== false) {
            return true;
        }
    }
    if (strlen($token) >= 4) {
        foreach (preg_split('/[^a-z0-9]+/', $candidate) as $word) {
            if ($word === '') {
                continue;
            }
            if (candidate_token_fuzzy_match($word, $token)) {
                return true;
            }
        }
    }
    return false;
}

function score_candidate($normalizedQuery, $tokens, $normalizedCandidate)
{
    if ($normalizedQuery === '' || $normalizedCandidate === '') {
        return 0.0;
    }
    $score = 0.0;
    $matchedTokens = 0;
    $missedStrongTokens = 0;
    foreach ($tokens as $token) {
        $matched = candidate_matches_token($normalizedCandidate, $token);
        $weak = weak_signal_token($token);
        if ($matched) {
            $matchedTokens++;
            if ($weak) {
                $score += 0.35;
            } else {
                $length = strlen($token);
                $score += $length >= 6 ? 1.6 : ($length >= 4 ? 1.2 : 0.8);
            }
        } elseif (!$weak && strlen($token) >= 7) {
            $missedStrongTokens++;
        }
    }
    if ($matchedTokens > 0) {
        $score += floatval($matchedTokens) / max(1.0, floatval(count($tokens)));
    }
    $score -= $missedStrongTokens * 0.42;
    if (strpos($normalizedCandidate, $normalizedQuery) !== false || strpos($normalizedQuery, $normalizedCandidate) !== false) {
        $score += 1.4;
    }
    $queryDigits = preg_replace('/\D+/', '', $normalizedQuery);
    $candidateDigits = preg_replace('/\D+/', '', $normalizedCandidate);
    if ($queryDigits !== '' && $candidateDigits !== '') {
        if ($queryDigits === $candidateDigits) {
            $score += 1.2;
        } elseif (strpos($queryDigits, $candidateDigits) !== false || strpos($candidateDigits, $queryDigits) !== false) {
            $score += 0.6;
        }
    }
    if (!empty($tokens) && strpos($normalizedCandidate, $tokens[0]) === 0) {
        $score += 0.3;
    }
    return max(0.0, $score);
}

function confidence_from_score($score, $tokenCount)
{
    $denom = max(2.0, $tokenCount * 1.65);
    $base = $score / $denom;
    if ($tokenCount <= 1 && $score >= 1.8) {
        $base = max($base, min(0.94, 0.52 + $score * 0.12));
    }
    return max(0.05, min(0.99, $base));
}

function alias_texts($values)
{
    $out = array();
    foreach ($values as $value) {
        $clean = short_text($value, 255);
        $normalized = normalize_text($clean);
        if ($normalized === '' || strlen($normalized) < 3) {
            continue;
        }
        if (count(preg_split('/\s+/', $normalized)) > 8) {
            continue;
        }
        $out[$clean] = true;
    }
    return array_keys($out);
}

function short_text($value, $maxLength)
{
    $clean = text($value);
    return strlen($clean) <= $maxLength ? $clean : trim(substr($clean, 0, $maxLength));
}

function next_tid($db, $tipus)
{
    $stmt = $db->prepare("SELECT IFNULL(MAX(Tid), 0) AS max_tid FROM raktar_tortenet WHERE tipus=?");
    if (!$stmt) {
        throw new Exception('Tid lekérdezési hiba.');
    }
    $stmt->bind_param('i', $tipus);
    $stmt->execute();
    $result = $stmt->get_result();
    $row = $result ? $result->fetch_assoc() : null;
    $stmt->close();
    return $row ? intval($row['max_tid']) + 1 : 1;
}

function ai_product_name_by_id($db, $termekId)
{
    if (!$termekId || intval($termekId) <= 0) {
        return '';
    }
    return text(single_value($db, "SELECT nev FROM termekek WHERE id=" . intval($termekId) . " LIMIT 1"));
}

function ai_job_name_by_id($db, $jobId)
{
    if (!$jobId || intval($jobId) <= 0) {
        return '';
    }
    return text(single_value($db, "SELECT munkanev FROM munkak WHERE id=" . intval($jobId) . " LIMIT 1"));
}

function document_type_lookup($db, $jobId)
{
    $lookup = array();
    $stmt = $db->prepare("SELECT fajlnev, tipus FROM dokumentumok WHERE munka=? ORDER BY tipus ASC, fajlnev ASC");
    if (!$stmt) {
        return $lookup;
    }
    $stmt->bind_param('i', $jobId);
    $stmt->execute();
    $result = $stmt->get_result();
    while ($result && ($row = $result->fetch_assoc())) {
        $fileName = strtolower(text($row['fajlnev']));
        if ($fileName === '') {
            continue;
        }
        $lookup[$fileName] = document_type_label(intval($row['tipus']));
        $lookup[str_replace('\\', '/', $fileName)] = document_type_label(intval($row['tipus']));
    }
    $stmt->close();
    return $lookup;
}

function document_type_label($tipus)
{
    switch (intval($tipus)) {
        case 0:
            return 'Árajánlat';
        case 1:
            return 'Tervrajz';
        case 2:
            return 'Felmérési napló';
        case 3:
            return 'Kivitelezői nyilatkozat';
        case 4:
            return 'Teljesítési igazolás';
        default:
            return 'Egyéb';
    }
}

function infer_document_type($fileName)
{
    return is_plan_file($fileName) ? 'Tervrajz' : 'Egyéb';
}

function is_plan_file($fileName)
{
    $lower = strtolower(text($fileName));
    return preg_match('/\.(pdf|png|jpg|jpeg|webp)$/', $lower) === 1;
}

function mime_type_for_file($path)
{
    $lower = strtolower($path);
    if (preg_match('/\.pdf$/', $lower)) {
        return 'application/pdf';
    }
    if (preg_match('/\.png$/', $lower)) {
        return 'image/png';
    }
    if (preg_match('/\.(jpg|jpeg)$/', $lower)) {
        return 'image/jpeg';
    }
    if (preg_match('/\.webp$/', $lower)) {
        return 'image/webp';
    }
    return 'application/octet-stream';
}

function job_document_dirs($job)
{
    $base = realpath(__DIR__ . API_DOC_ROOT);
    if ($base === false) {
        return array();
    }
    $nameFolder = normalize_folder_component(str_replace(' ', '_', text(get_value($job, 'munkanev'))));
    $addressFolder = normalize_folder_component(str_replace(' ', '_', text(get_value($job, 'munkacime'))));
    $mappaFolder = normalize_folder_component(text(get_value($job, 'mappa_nev')));
    $candidates = array();
    if ($nameFolder !== '' || $addressFolder !== '') {
        $candidates[] = $base . DIRECTORY_SEPARATOR . trim($nameFolder . ' ' . $addressFolder);
    }
    if ($mappaFolder !== '') {
        $candidates[] = $base . DIRECTORY_SEPARATOR . $mappaFolder;
        if ($addressFolder !== '') {
            $candidates[] = $base . DIRECTORY_SEPARATOR . trim($mappaFolder . ' ' . $addressFolder);
        }
    }

    $dirs = array();
    foreach ($candidates as $candidate) {
        if ($candidate && !in_array($candidate, $dirs, true)) {
            $dirs[] = $candidate;
        }
    }
    if (!empty($dirs)) {
        return $dirs;
    }
    return array($base);
}

/**
 * Google Drive „Saját meghajtó” gyökérétől számított mappa, ahol a rajz fájlokat keressük (fájlnév nélkül).
 */
function job_drive_segment_middle_applies($job)
{
    $mid = trim(str_replace('\\', '/', API_DRIVE_SEGMENT_MIDDLE), '/');
    if ($mid === '') {
        return false;
    }
    $general = trim(text(get_value($job, 'general_mappa')));
    $excludeCsv = trim(text(API_DRIVE_SEGMENT_MIDDLE_EXCLUDE_GENERALS));
    foreach (array_map('trim', explode(',', $excludeCsv)) as $token) {
        if ($token !== '' && strcasecmp($general, $token) === 0) {
            return false;
        }
    }
    $onlyCsv = trim(text(API_DRIVE_SEGMENT_MIDDLE_FOR_GENERALS_ONLY));
    if ($onlyCsv === '') {
        return true;
    }
    foreach (array_map('trim', explode(',', $onlyCsv)) as $token) {
        if ($token !== '' && strcasecmp($general, $token) === 0) {
            return true;
        }
    }
    return false;
}

function job_drive_plans_base_path($job)
{
    $general = trim(text(get_value($job, 'general_mappa')));
    $munka = trim(text(get_value($job, 'mappa_nev')));
    if ($general === '' || $munka === '') {
        return null;
    }
    if (API_DRIVE_USE_MUNKAK_SEGMENT) {
        $middle = 'Munkák/' . $general . '/' . $munka;
    } else {
        $middle = $general . '/' . $munka;
    }
    $parts = array();
    $pfx = trim(str_replace('\\', '/', API_DRIVE_LOGICAL_PREFIX), '/');
    if ($pfx !== '') {
        $parts[] = $pfx;
    }
    if (job_drive_segment_middle_applies($job)) {
        $parts[] = trim(str_replace('\\', '/', API_DRIVE_SEGMENT_MIDDLE), '/');
    }
    $parts[] = $middle;
    return implode('/', $parts);
}

function job_drive_logical_path($job, $relativePath)
{
    $base = job_drive_plans_base_path($job);
    $rel = str_replace('\\', '/', ltrim(text($relativePath), '/'));
    if ($base === null || $rel === '') {
        return null;
    }
    return $base . '/' . $rel;
}

function normalize_folder_component($value)
{
    $clean = text($value);
    if ($clean === '') {
        return '';
    }
    $trans = @iconv('UTF-8', 'ASCII//TRANSLIT//IGNORE', $clean);
    return $trans !== false ? $trans : $clean;
}

function encode_document_id($jobId, $relativePath)
{
    return base64url_encode($jobId . '|' . $relativePath);
}

function decode_document_id($documentId)
{
    $raw = base64url_decode($documentId);
    if ($raw === null || strpos($raw, '|') === false) {
        return null;
    }
    $parts = explode('|', $raw, 2);
    return array(
        'munka_id' => intval($parts[0]),
        'relative_path' => $parts[1]
    );
}

function stream_document($document)
{
    if (!is_file($document['file'])) {
        json_response(404, array('ok' => false, 'error' => 'Dokumentum nem talalhato'));
    }
    header('Content-Type: ' . $document['mime_type']);
    header('Content-Disposition: inline; filename="' . str_replace('"', '', $document['name']) . '"');
    header('Content-Length: ' . filesize($document['file']));
    readfile($document['file']);
    exit;
}

function issue_token($userId, $userName, $deviceId)
{
    $header = array('alg' => 'HS256', 'typ' => 'JWT');
    $payload = array(
        'sub' => first_non_blank(array($userName, 'mobile')),
        'user_id' => strval($userId),
        'device_id' => first_non_blank(array($deviceId, 'android-unknown')),
        'exp' => round(microtime(true) * 1000) + (12 * 60 * 60 * 1000)
    );
    $encodedHeader = base64url_encode(json_encode($header));
    $encodedPayload = base64url_encode(json_encode($payload));
    $signature = base64url_encode(hash_hmac('sha256', $encodedHeader . '.' . $encodedPayload, API_TOKEN_SECRET, true));
    return $encodedHeader . '.' . $encodedPayload . '.' . $signature;
}

function verify_token($token)
{
    $parts = explode('.', text($token));
    if (count($parts) !== 3) {
        return null;
    }
    $expected = base64url_encode(hash_hmac('sha256', $parts[0] . '.' . $parts[1], API_TOKEN_SECRET, true));
    if (!hash_equals_safe($expected, $parts[2])) {
        return null;
    }
    $payloadJson = base64url_decode($parts[1]);
    $payload = $payloadJson ? json_decode($payloadJson, true) : null;
    if (!is_array($payload)) {
        return null;
    }
    $exp = isset($payload['exp']) ? intval($payload['exp']) : 0;
    if ($exp > 0 && round(microtime(true) * 1000) > $exp) {
        return null;
    }
    return $payload;
}

function require_auth()
{
    $header = '';
    if (isset($_SERVER['HTTP_AUTHORIZATION'])) {
        $header = $_SERVER['HTTP_AUTHORIZATION'];
    } elseif (function_exists('getallheaders')) {
        $headers = getallheaders();
        if (isset($headers['Authorization'])) {
            $header = $headers['Authorization'];
        }
    }
    if (stripos($header, 'Bearer ') !== 0) {
        json_response(401, array('ok' => false, 'error' => 'Hianyzik a Bearer token'));
    }
    $auth = verify_token(trim(substr($header, 7)));
    if (!$auth) {
        json_response(401, array('ok' => false, 'error' => 'Ervenytelen vagy lejart token'));
    }
    return $auth;
}

function require_icon_write_access()
{
    $syncKey = getenv('API_ICON_SYNC_KEY');
    if ($syncKey === false || trim($syncKey) === '') {
        $syncKey = API_TOKEN_SECRET;
    }
    $provided = '';
    if (isset($_SERVER['HTTP_X_RAKTAR_SYNC_KEY'])) {
        $provided = trim(strval($_SERVER['HTTP_X_RAKTAR_SYNC_KEY']));
    }
    if ($provided !== '' && hash_equals_safe(strval($syncKey), $provided)) {
        return array('sub' => 'desktop-sync', 'user_id' => '0');
    }
    return require_auth();
}

function read_json_body()
{
    $raw = file_get_contents('php://input');
    if (!$raw) {
        return array();
    }
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : array();
}

function query_param($name)
{
    return isset($_GET[$name]) ? trim($_GET[$name]) : '';
}

function path_segments($path)
{
    $trimmed = trim($path, '/');
    return $trimmed === '' ? array() : explode('/', $trimmed);
}

function request_path()
{
    $uri = isset($_SERVER['REQUEST_URI']) ? $_SERVER['REQUEST_URI'] : '/';
    $path = parse_url($uri, PHP_URL_PATH);
    $scriptDir = str_replace('\\', '/', dirname(isset($_SERVER['SCRIPT_NAME']) ? $_SERVER['SCRIPT_NAME'] : ''));
    if ($scriptDir !== '' && $scriptDir !== '/' && strpos($path, $scriptDir) === 0) {
        $path = substr($path, strlen($scriptDir));
    }
    return '/' . ltrim($path, '/');
}

function request_method()
{
    return isset($_SERVER['REQUEST_METHOD']) ? strtoupper($_SERVER['REQUEST_METHOD']) : 'GET';
}

function require_method($expected)
{
    if (request_method() !== strtoupper($expected)) {
        json_response(405, array('ok' => false, 'error' => 'Method not allowed'));
    }
}

function json_response($status, $body)
{
    http_response_code($status);
    header('Content-Type: application/json; charset=utf-8');
    $flags = JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES;
    if (defined('JSON_INVALID_UTF8_SUBSTITUTE')) {
        $flags |= JSON_INVALID_UTF8_SUBSTITUTE;
    }
    $encoded = json_encode($body, $flags);
    if ($encoded === false) {
        $encoded = json_encode(array('ok' => false, 'error' => 'JSON kodolasi hiba'), JSON_UNESCAPED_UNICODE);
    }
    echo $encoded;
    exit;
}

function result_rows($stmt)
{
    $result = $stmt->get_result();
    $rows = array();
    while ($result && ($row = $result->fetch_assoc())) {
        $rows[] = $row;
    }
    return $rows;
}

function map_int_keys($rows, $keys)
{
    foreach ($rows as &$row) {
        foreach ($keys as $key) {
            if (isset($row[$key])) {
                $row[$key] = intval($row[$key]);
            }
        }
    }
    return $rows;
}

function compare_documents($a, $b)
{
    $aPlan = !empty($a['is_plan']);
    $bPlan = !empty($b['is_plan']);
    if ($aPlan !== $bPlan) {
        return $aPlan ? -1 : 1;
    }
    return strcasecmp(text(get_value($a, 'name')), text(get_value($b, 'name')));
}

function compare_confidence($a, $b)
{
    $left = default_float(get_value($b, 'confidence'), 0.0);
    $right = default_float(get_value($a, 'confidence'), 0.0);
    if ($left == $right) {
        return 0;
    }
    return $left > $right ? 1 : -1;
}

function single_value($db, $sql)
{
    $result = $db->query($sql);
    if (!$result) {
        return null;
    }
    $row = $result->fetch_row();
    $result->close();
    return $row ? $row[0] : null;
}

function single_value_prepared($db, $sql, $params)
{
    $stmt = $db->prepare($sql);
    if (!$stmt) {
        return null;
    }
    if (!empty($params)) {
        $types = '';
        $refs = array();
        foreach ($params as $param) {
            $types .= 's';
            $refs[] = $param;
        }
        $bindParams = array_merge(array($types), $refs);
        call_user_func_array(array($stmt, 'bind_param'), ref_values($bindParams));
    }
    $stmt->execute();
    $result = $stmt->get_result();
    $row = $result ? $result->fetch_row() : null;
    $stmt->close();
    return $row ? $row[0] : null;
}

function query_or_throw($db, $sql)
{
    if (!$db->query($sql)) {
        throw new Exception('SQL hiba: ' . $db->error);
    }
}

function query_ignore($db, $sql)
{
    try {
        $db->query($sql);
    } catch (Throwable $e) {
        // PHP 8+ mysqli dobhat (pl. duplikált index / oszlop) — ezek idempotens DDL-ek, elnyeljük.
    }
}

function sql_string($db, $value)
{
    return "'" . $db->real_escape_string(text($value)) . "'";
}

function sql_nullable_string($db, $value)
{
    $clean = text($value);
    return $clean === '' ? 'NULL' : sql_string($db, $clean);
}

function sql_float($value)
{
    return str_replace(',', '.', strval(default_float($value, 0.0)));
}

function sql_nullable_int($value)
{
    return $value === null ? 'NULL' : strval(intval($value));
}

function base64url_encode($data)
{
    return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
}

function base64url_decode($data)
{
    $pad = strlen($data) % 4;
    if ($pad) {
        $data .= str_repeat('=', 4 - $pad);
    }
    $decoded = base64_decode(strtr($data, '-_', '+/'), true);
    return $decoded === false ? null : $decoded;
}

function hash_equals_safe($left, $right)
{
    if (function_exists('hash_equals')) {
        return hash_equals($left, $right);
    }
    if (strlen($left) !== strlen($right)) {
        return false;
    }
    $res = 0;
    $length = strlen($left);
    for ($i = 0; $i < $length; $i++) {
        $res |= ord($left[$i]) ^ ord($right[$i]);
    }
    return $res === 0;
}

function serialize_alternatives($value)
{
    if (!is_array($value)) {
        return text($value);
    }
    $parts = array();
    foreach ($value as $item) {
        $item = trim(text($item));
        if ($item !== '') {
            $parts[] = $item;
        }
    }
    return implode(' | ', $parts);
}

function ref_values($arr)
{
    $refs = array();
    foreach ($arr as $key => $value) {
        $refs[$key] = &$arr[$key];
    }
    return $refs;
}

function get_value($array, $key)
{
    return is_array($array) && array_key_exists($key, $array) ? $array[$key] : null;
}

function text($value)
{
    return trim($value === null ? '' : strval($value));
}

function default_float($value, $fallback)
{
    if ($value === null || $value === '') {
        return floatval($fallback);
    }
    return floatval(str_replace(',', '.', strval($value)));
}

function format_quantity($value)
{
    $number = default_float($value, 0.0);
    if (abs($number - round($number)) < 0.0001) {
        return strval(intval(round($number)));
    }
    $textValue = number_format($number, 3, '.', '');
    return rtrim(rtrim($textValue, '0'), '.');
}

function nullable_float($value)
{
    if ($value === null || $value === '') {
        return null;
    }
    return floatval(str_replace(',', '.', strval($value)));
}

function nullable_int($value)
{
    if ($value === null || $value === '') {
        return null;
    }
    return intval($value);
}

function nullable_string($value)
{
    $clean = text($value);
    return $clean === '' ? null : $clean;
}

function first_non_blank($values)
{
    foreach ($values as $value) {
        $clean = text($value);
        if ($clean !== '') {
            return $clean;
        }
    }
    return '';
}
