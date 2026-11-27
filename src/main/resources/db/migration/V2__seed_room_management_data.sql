-- Optional development seed. Run after V1 in a non-production database.
-- Uses existing users and rooms when present; no existing row is deleted.

INSERT INTO homestay (name, description, address, cover_image, price, score, review_count, status)
SELECT '云栖·庭院雅居', '安静的城市庭院民宿', '杭州市西湖区云栖路 18 号', 'https://images.unsplash.com/photo-1600585154340-be6161a56a0c?auto=format&fit=crop&w=1200&q=85', 368, 4.8, 0, 1
WHERE NOT EXISTS (SELECT 1 FROM homestay WHERE name = '云栖·庭院雅居');
INSERT INTO homestay (name, description, address, cover_image, price, score, review_count, status)
SELECT '云岚·山景小筑', '山景与晨雾相伴', '黄山市汤口镇山岚路 6 号', 'https://images.unsplash.com/photo-1510798831971-661eb04b3739?auto=format&fit=crop&w=1200&q=85', 428, 4.7, 0, 1
WHERE NOT EXISTS (SELECT 1 FROM homestay WHERE name = '云岚·山景小筑');
INSERT INTO homestay (name, description, address, cover_image, price, score, review_count, status)
SELECT '云海·海风客舍', '步行可达海岸线', '厦门市曾厝垵海风巷 12 号', 'https://images.unsplash.com/photo-1499793983690-e29da59ef1c2?auto=format&fit=crop&w=1200&q=85', 498, 4.9, 0, 1
WHERE NOT EXISTS (SELECT 1 FROM homestay WHERE name = '云海·海风客舍');
INSERT INTO homestay (name, description, address, cover_image, price, score, review_count, status)
SELECT '云城·古韵里院', '老城巷弄中的独立院落', '西安市碑林区南门里 28 号', 'https://images.unsplash.com/photo-1618840423809-019409305e66?auto=format&fit=crop&w=1200&q=85', 398, 4.6, 0, 1
WHERE NOT EXISTS (SELECT 1 FROM homestay WHERE name = '云城·古韵里院');
INSERT INTO homestay (name, description, address, cover_image, price, score, review_count, status)
SELECT '云湖·湖畔慢居', '临湖观景与休闲住宿', '苏州市吴中区湖畔路 88 号', 'https://images.unsplash.com/photo-1600340062385-f4aa726fca50?auto=format&fit=crop&w=1200&q=85', 458, 4.8, 0, 1
WHERE NOT EXISTS (SELECT 1 FROM homestay WHERE name = '云湖·湖畔慢居');

-- Each seeded homestay receives two room types. The existing room_type.homestay_id
-- is retained solely to support the current user-side room-type selection API.
INSERT INTO room_type (homestay_id, name, description, bed_type, max_guests, price, status)
SELECT h.id, t.name, t.description, t.bed_type, t.max_guests, t.price, 1
FROM homestay h
JOIN (
    SELECT '云栖·庭院雅居' homestay_name, '大床房' name, '带独立庭院景观' description, '大床' bed_type, 2 max_guests, 368 price
    UNION ALL SELECT '云栖·庭院雅居', '2B2B套房', '两室两卫，适合家庭入住', '2室2卫', 4, 568
    UNION ALL SELECT '云岚·山景小筑', '双床房', '面向山景的双床布局', '双床', 2, 428
    UNION ALL SELECT '云岚·山景小筑', '2B2B套房', '两室两卫，带起居空间', '2室2卫', 4, 628
    UNION ALL SELECT '云海·海风客舍', '大床房', '面朝大海的大床房', '大床', 2, 498
    UNION ALL SELECT '云海·海风客舍', '2B2B套房', '两室两卫，适合家庭入住', '2室2卫', 4, 698
    UNION ALL SELECT '云城·古韵里院', '大床房', '近古城墙的舒适大床房', '大床', 2, 398
    UNION ALL SELECT '云城·古韵里院', '2B2B套房', '两室两卫，带独立庭院空间', '2室2卫', 4, 598
    UNION ALL SELECT '云湖·湖畔慢居', '大床房', '湖面景观大床房', '大床', 2, 458
    UNION ALL SELECT '云湖·湖畔慢居', '2B2B套房', '两室两卫，适合多人休闲', '2室2卫', 4, 658
) t ON t.homestay_name = h.name
WHERE NOT EXISTS (
    SELECT 1 FROM room_type rt WHERE rt.homestay_id = h.id AND rt.name = t.name
);

-- Three individually numbered rooms per seeded room type.
INSERT INTO room (homestay_id, room_type_id, room_number, price, max_guests, status)
SELECT rt.homestay_id, rt.id, CONCAT(rt.id, suffix.room_suffix), rt.price, rt.max_guests, 1
FROM room_type rt
JOIN (SELECT '01' room_suffix UNION ALL SELECT '02' UNION ALL SELECT '03') suffix
WHERE rt.homestay_id IN (
    SELECT id FROM homestay WHERE name IN ('云栖·庭院雅居', '云岚·山景小筑', '云海·海风客舍', '云城·古韵里院', '云湖·湖畔慢居')
)
AND NOT EXISTS (
    SELECT 1 FROM room r
    WHERE r.homestay_id = rt.homestay_id AND r.room_number = CONCAT(rt.id, suffix.room_suffix)
);

-- Four test orders cover the supported lifecycle states. They use the first four
-- seeded rooms and any existing system user, so production user records are untouched.
INSERT INTO orders (order_no, user_id, homestay_id, room_type_id, room_id, check_in_date, check_out_date, guest_count, total_price, status, contact_name, contact_phone, remark)
SELECT 'SEED-PENDING-001', u.id, r.homestay_id, r.room_type_id, r.id, CURDATE() + INTERVAL 20 DAY, CURDATE() + INTERVAL 22 DAY, 2, rt.price * 2, 'PENDING', '测试住客', '13800000001', '测试待确认订单'
FROM room r JOIN room_type rt ON rt.id = r.room_type_id CROSS JOIN (SELECT id FROM sys_user ORDER BY id LIMIT 1) u
WHERE NOT EXISTS (SELECT 1 FROM orders WHERE order_no = 'SEED-PENDING-001') ORDER BY r.id LIMIT 1;
INSERT INTO orders (order_no, user_id, homestay_id, room_type_id, room_id, check_in_date, check_out_date, guest_count, total_price, status, contact_name, contact_phone, remark)
SELECT 'SEED-CONFIRMED-001', u.id, r.homestay_id, r.room_type_id, r.id, CURDATE() + INTERVAL 30 DAY, CURDATE() + INTERVAL 32 DAY, 2, rt.price * 2, 'CONFIRMED', '测试住客', '13800000002', '测试已确认订单'
FROM room r JOIN room_type rt ON rt.id = r.room_type_id CROSS JOIN (SELECT id FROM sys_user ORDER BY id LIMIT 1) u
WHERE NOT EXISTS (SELECT 1 FROM orders WHERE order_no = 'SEED-CONFIRMED-001') ORDER BY r.id LIMIT 1 OFFSET 1;
INSERT INTO orders (order_no, user_id, homestay_id, room_type_id, room_id, check_in_date, check_out_date, guest_count, total_price, status, contact_name, contact_phone, remark)
SELECT 'SEED-COMPLETED-001', u.id, r.homestay_id, r.room_type_id, r.id, CURDATE() - INTERVAL 10 DAY, CURDATE() - INTERVAL 8 DAY, 2, rt.price * 2, 'COMPLETED', '测试住客', '13800000003', '测试已完成订单'
FROM room r JOIN room_type rt ON rt.id = r.room_type_id CROSS JOIN (SELECT id FROM sys_user ORDER BY id LIMIT 1) u
WHERE NOT EXISTS (SELECT 1 FROM orders WHERE order_no = 'SEED-COMPLETED-001') ORDER BY r.id LIMIT 1 OFFSET 2;
INSERT INTO orders (order_no, user_id, homestay_id, room_type_id, room_id, check_in_date, check_out_date, guest_count, total_price, status, contact_name, contact_phone, remark)
SELECT 'SEED-CANCELLED-001', u.id, r.homestay_id, r.room_type_id, r.id, CURDATE() + INTERVAL 40 DAY, CURDATE() + INTERVAL 42 DAY, 2, rt.price * 2, 'CANCELLED', '测试住客', '13800000004', '测试已取消订单'
FROM room r JOIN room_type rt ON rt.id = r.room_type_id CROSS JOIN (SELECT id FROM sys_user ORDER BY id LIMIT 1) u
WHERE NOT EXISTS (SELECT 1 FROM orders WHERE order_no = 'SEED-CANCELLED-001') ORDER BY r.id LIMIT 1 OFFSET 3;
