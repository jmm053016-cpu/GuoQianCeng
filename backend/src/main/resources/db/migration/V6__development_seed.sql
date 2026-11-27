INSERT INTO shop (
    id, name, phone, address, business_hours_json, announcement,
    pickup_enabled, delivery_enabled, delivery_rule_json, status
) VALUES (
    1,
    '示例蛋糕店',
    '请在后台配置联系电话',
    '请在后台配置门店地址',
    JSON_OBJECT('monday', JSON_ARRAY('09:00-21:00'), 'tuesday', JSON_ARRAY('09:00-21:00'), 'wednesday', JSON_ARRAY('09:00-21:00'), 'thursday', JSON_ARRAY('09:00-21:00'), 'friday', JSON_ARRAY('09:00-21:00'), 'saturday', JSON_ARRAY('09:00-21:00'), 'sunday', JSON_ARRAY('09:00-21:00')),
    '欢迎光临，提前预约可减少等待时间',
    1,
    1,
    JSON_OBJECT('defaultHoldMinutes', 15, 'standardMinAdvanceMinutes', 360, 'customMinAdvanceMinutes', 2880, 'zones', JSON_ARRAY()),
    'OPEN'
);

INSERT INTO admin_role (id, code, name) VALUES
    (1, 'OWNER', '店长/管理员'),
    (2, 'STAFF', '店员/运营'),
    (3, 'PRODUCTION', '制作人员');

INSERT INTO category (id, shop_id, name, sort_no, status) VALUES
    (1, 1, '全部蛋糕', 0, 'ACTIVE');
