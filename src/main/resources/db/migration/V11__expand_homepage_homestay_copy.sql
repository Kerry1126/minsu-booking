-- Keep the database copy aligned with the fuller guest-facing homepage text.
UPDATE homestay
SET description = CASE name
    WHEN '云宿·山景民宿' THEN '藏在安吉山谷的原木民宿，清晨推窗见云雾，傍晚可在露台喝茶看日落。'
    WHEN '云隐·山居雅宿' THEN '被山林与溪谷环抱的温暖居所，以木香、晨雾和慢节奏迎接每一位旅人。'
    WHEN '云端·静谧小屋' THEN '远离城市喧闹的田野小屋，拥有私享庭院、手冲咖啡和刚刚好的安静时光。'
    WHEN '云栖·庭院雅居' THEN '西湖山麓的一座花园庭院，近云栖竹径与茶园，在城市里也能拥有松弛假期。'
    WHEN '云岚·山景小筑' THEN '黄山脚下的山景小筑，靠近登山换乘点，为每一次山行准备温暖舒适的归处。'
    WHEN '云海·海风客舍' THEN '厦门海岸线旁的海风客舍，步行可到沙滩与文艺街区，把假期交给潮汐和落日。'
    WHEN '云城·古韵里院' THEN '藏在古城巷弄的独立院落，青砖木门与灯影相伴，适合慢慢感受古都气韵。'
    WHEN '云湖·湖畔慢居' THEN '临湖而居的度假空间，湖畔骑行、湿地漫步与四季波光都在窗前。'
    ELSE description
END,
address = CASE name
    WHEN '云宿·山景民宿' THEN '浙江省湖州市安吉县天荒坪镇山谷路 16 号'
    WHEN '云端·静谧小屋' THEN '浙江省杭州市临安区天目山镇云端路 9 号'
    ELSE address
END
WHERE name IN (
    '云宿·山景民宿', '云隐·山居雅宿', '云端·静谧小屋', '云栖·庭院雅居',
    '云岚·山景小筑', '云海·海风客舍', '云城·古韵里院', '云湖·湖畔慢居'
);
