-- Enrich guest-facing homestay summaries and addresses without changing
-- identifiers, prices, availability, room types or booking data.
UPDATE homestay
SET
    description = CASE name
        WHEN '云宿·山景民宿' THEN '山谷云雾间的原木民宿，推窗见山，适合轻徒步、喝茶与慢享假期。'
        WHEN '云隐·山居雅宿' THEN '藏在山林里的温暖居所，以木香、晨雾和溪谷声陪伴每一次停留。'
        WHEN '云端·静谧小屋' THEN '远离喧闹的田野小屋，拥有私享庭院、咖啡时光和恰到好处的安静。'
        WHEN '云栖·庭院雅居' THEN '西湖山麓的一座花园庭院，近云栖竹径与茶园，适合城市里的轻度假。'
        WHEN '云岚·山景小筑' THEN '黄山脚下的山景小筑，方便登山出行，也为归来的旅人准备温暖休憩。'
        WHEN '云海·海风客舍' THEN '厦门海岸线旁的海风客舍，步行可至沙滩，在潮汐和落日里慢享假期。'
        WHEN '云城·古韵里院' THEN '古城巷弄中的独立院落，青砖木门与夜游路线，感受古都的从容。'
        WHEN '云湖·湖畔慢居' THEN '临湖而居的度假空间，湖畔骑行、湿地漫步与四季波光近在窗前。'
        ELSE description
    END,
    address = CASE name
        WHEN '云宿·山景民宿' THEN '浙江省湖州市安吉县山谷路 16 号'
        WHEN '云隐·山居雅宿' THEN '浙江省丽水市松阳县竹溪路 28 号'
        WHEN '云端·静谧小屋' THEN '浙江省杭州市临安区天目山镇云端路 9 号'
        WHEN '云栖·庭院雅居' THEN '浙江省杭州市西湖区云栖路 18 号'
        WHEN '云岚·山景小筑' THEN '安徽省黄山市黄山区汤口镇山岚路 6 号'
        WHEN '云海·海风客舍' THEN '福建省厦门市思明区曾厝垵海风巷 12 号'
        WHEN '云城·古韵里院' THEN '陕西省西安市碑林区南门里 28 号'
        WHEN '云湖·湖畔慢居' THEN '江苏省苏州市吴中区金庭镇湖畔路 88 号'
        ELSE address
    END
WHERE name IN (
    '云宿·山景民宿', '云隐·山居雅宿', '云端·静谧小屋', '云栖·庭院雅居',
    '云岚·山景小筑', '云海·海风客舍', '云城·古韵里院', '云湖·湖畔慢居'
);
