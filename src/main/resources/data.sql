INSERT INTO homestay (name, description, address, cover_image, price, score, status)
SELECT seed.name, seed.description, seed.address, seed.cover_image, seed.price, seed.score, 1
FROM (
    SELECT '云宿·山景民宿' AS name, '藏在安吉山谷的原木民宿，清晨推窗见云雾，傍晚可在露台喝茶看日落。' AS description, '浙江省湖州市安吉县天荒坪镇山谷路 16 号' AS address, '/images/homestay1.jpg' AS cover_image, 400 AS price, 4.80 AS score
    UNION ALL SELECT '云隐·山居雅宿', '被山林与溪谷环抱的温暖居所，以木香、晨雾和慢节奏迎接每一位旅人。', '浙江省丽水市松阳县四都乡竹溪路 28 号', '/images/homestay2.jpg', 500, 4.90
    UNION ALL SELECT '云端·静谧小屋', '远离城市喧闹的田野小屋，拥有私享庭院、手冲咖啡和刚刚好的安静时光。', '浙江省杭州市临安区天目山镇云端路 9 号', '/images/homestay1.jpg', 400, 4.70
    UNION ALL SELECT '云栖·庭院雅居', '西湖山麓的一座花园庭院，近云栖竹径与茶园，在城市里也能拥有松弛假期。', '浙江省杭州市西湖区云栖路 18 号', '/images/homestay2.jpg', 500, 4.80
    UNION ALL SELECT '云岚·山景小筑', '黄山脚下的山景小筑，靠近登山换乘点，为每一次山行准备温暖舒适的归处。', '安徽省黄山市黄山区汤口镇山岚路 6 号', '/images/homestay1.jpg', 500, 4.70
    UNION ALL SELECT '云海·海风客舍', '厦门海岸线旁的海风客舍，步行可到沙滩与文艺街区，把假期交给潮汐和落日。', '福建省厦门市思明区曾厝垵海风巷 12 号', '/images/yunhai-haifeng-keshe.jpg', 600, 4.90
    UNION ALL SELECT '云城·古韵里院', '藏在古城巷弄的独立院落，青砖木门与灯影相伴，适合慢慢感受古都气韵。', '陕西省西安市碑林区南门里 28 号', '/images/homestay2.jpg', 400, 4.60
    UNION ALL SELECT '云湖·湖畔慢居', '临湖而居的度假空间，湖畔骑行、湿地漫步与四季波光都在窗前。', '江苏省苏州市吴中区金庭镇湖畔路 88 号', '/images/homestay1.jpg', 500, 4.80
) seed
WHERE NOT EXISTS (SELECT 1 FROM homestay existing WHERE existing.name = seed.name);

INSERT INTO room_type (homestay_id, name, description, bed_type, max_guests, price, total_count, status)
SELECT h.id, options.name, options.description, options.bed_type, options.max_guests, options.price,
       CASE WHEN options.name = '2B2B套房' THEN 1 ELSE 3 END, 1
FROM homestay h
CROSS JOIN (
    SELECT '大床房' AS name, '舒适大床房，适合双人入住' AS description, '大床' AS bed_type, 2 AS max_guests, 400 AS price
    UNION ALL SELECT '双床房', '双床布局，适合好友结伴入住', '双床', 2, 500
    UNION ALL SELECT '2B2B套房', '两室两卫套房，适合家庭或多人同行', '2室2卫', 4, 800
) options
WHERE NOT EXISTS (
    SELECT 1 FROM room_type existing
    WHERE existing.homestay_id = h.id AND existing.name = options.name
);

-- 每家民宿只保留一间 2B2B 套房；已有订单关联的房间不做删除，避免影响历史订单。
UPDATE room_type
SET total_count = 1
WHERE name = '2B2B套房';

DELETE r
FROM room r
INNER JOIN room_type rt ON rt.id = r.room_type_id
LEFT JOIN orders o ON o.room_id = r.id
WHERE rt.name = '2B2B套房'
  AND RIGHT(r.room_number, 2) IN ('02', '03')
  AND o.id IS NULL;

INSERT INTO room (homestay_id, room_type_id, room_number, price, max_guests, status)
SELECT rt.homestay_id, rt.id, CONCAT('R', rt.id, '-', room_suffix.number_suffix), rt.price, rt.max_guests, 1
FROM room_type rt
CROSS JOIN (
    SELECT '01' AS number_suffix UNION ALL SELECT '02' UNION ALL SELECT '03'
) room_suffix
WHERE NOT (rt.name = '2B2B套房' AND room_suffix.number_suffix <> '01')
  AND NOT EXISTS (
    SELECT 1 FROM room existing
    WHERE existing.homestay_id = rt.homestay_id
      AND existing.room_number = CONCAT('R', rt.id, '-', room_suffix.number_suffix)
);
