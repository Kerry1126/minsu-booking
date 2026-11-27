# 高并发防超卖验证

启动 Redis 和 Spring Boot 服务后，运行：

```bash
brew install redis
brew services start redis
INVENTORY_REDIS_ENABLED=true ./mvnw spring-boot:run
```

再打开一个终端运行：

```bash
node scripts/concurrency-booking-test.mjs
```

默认向同一民宿的同一房型、同一入住日期并发发送 30 个下单请求。当前每种房型有 3 个房间，因此结果应满足：

- `successCount` 不大于 3；
- 其余请求返回“所选日期已订完”；
- `noOversell` 为 `true`；
- 脚本会自动取消成功订单，避免污染演示数据。

可通过环境变量调整压测规模：

```bash
CONCURRENCY=100 TEST_HOMESTAY_ID=1 TEST_ROOM_TYPE_ID=1 node scripts/concurrency-booking-test.mjs
```

库存链路为：Redis Lua 原子预扣减 → MySQL `room_inventory` 乐观锁扣减 → 订单落库；任一环节失败会回补已扣库存。

## 本机验证结果

在 3 间同房型房间、同一入住日期的条件下，已执行 30 并发请求：

| 指标 | 结果 |
| --- | --- |
| 成功订单 | 3 |
| 库存不足拒绝 | 27 |
| 服务器错误 | 0 |
| 吞吐量 | 215.83 请求/秒 |
| 超卖 | 未发生 |

测试脚本会自动取消成功订单；演示数据库中的临时测试账号与测试记录也已清理。
