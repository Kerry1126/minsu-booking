-- Run once against minsu_booking. This migration keeps users, homestays and
-- rooms, but removes all historical booking records as requested.

-- Reviews depend on orders, so remove them first. Daily inventory is derived
-- from orders and must also be rebuilt after the order history is cleared.
DELETE FROM review;
DELETE FROM room_inventory;
DELETE FROM orders;

-- Use clear whole-hundred display prices throughout the guest experience.
UPDATE homestay
SET price = CASE name
    WHEN '云宿·山景民宿' THEN 400
    WHEN '云隐·山居雅宿' THEN 500
    WHEN '云端·静谧小屋' THEN 400
    WHEN '云栖·庭院雅居' THEN 500
    WHEN '云岚·山景小筑' THEN 500
    WHEN '云海·海风客舍' THEN 600
    WHEN '云城·古韵里院' THEN 400
    WHEN '云湖·湖畔慢居' THEN 500
    ELSE ROUND(price, -2)
END;

UPDATE room_type
SET name = CASE
        WHEN max_guests >= 4 THEN '2B2B套房'
        WHEN name LIKE '%双床%' THEN '双床房'
        ELSE '大床房'
    END,
    bed_type = CASE
        WHEN max_guests >= 4 THEN '2室2卫'
        WHEN name LIKE '%双床%' THEN '双床'
        ELSE '大床'
    END,
    description = CASE
        WHEN max_guests >= 4 THEN '两室两卫套房，适合家庭或多人同行'
        WHEN name LIKE '%双床%' THEN '双床布局，适合好友结伴入住'
        ELSE '舒适大床房，适合双人入住'
    END,
    price = CASE
        WHEN max_guests >= 4 THEN 800
        WHEN name LIKE '%双床%' THEN 500
        ELSE 400
    END
WHERE status = 1;

-- Ensure every active homestay has the three unified room-type choices.
INSERT INTO room_type (homestay_id, name, description, bed_type, max_guests, price, status)
SELECT h.id, options.name, options.description, options.bed_type,
       options.max_guests, options.price, 1
FROM homestay h
CROSS JOIN (
    SELECT '大床房' AS name, '舒适大床房，适合双人入住' AS description, '大床' AS bed_type, 2 AS max_guests, 400 AS price
    UNION ALL SELECT '双床房', '双床布局，适合好友结伴入住', '双床', 2, 500
    UNION ALL SELECT '2B2B套房', '两室两卫套房，适合家庭或多人同行', '2室2卫', 4, 800
) options
WHERE h.status = 1
  AND NOT EXISTS (
      SELECT 1 FROM room_type rt
      WHERE rt.homestay_id = h.id AND rt.name = options.name
  );

-- Each room type needs real rooms before it can be booked. Add three rooms
-- only for types that currently have none, preserving all existing rooms.
INSERT INTO room (homestay_id, room_type_id, room_number, price, max_guests, status)
SELECT rt.homestay_id, rt.id, CONCAT('R', rt.id, suffix.number_suffix),
       rt.price, rt.max_guests, 1
FROM room_type rt
CROSS JOIN (
    SELECT '01' AS number_suffix UNION ALL SELECT '02' UNION ALL SELECT '03'
) suffix
WHERE rt.status = 1
  AND NOT EXISTS (
      SELECT 1 FROM room r WHERE r.room_type_id = rt.id
  );

-- Keep existing room prices aligned with their selectable room type.
UPDATE room r
JOIN room_type rt ON rt.id = r.room_type_id
SET r.price = rt.price,
    r.max_guests = rt.max_guests
WHERE rt.status = 1;
