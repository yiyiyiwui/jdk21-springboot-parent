package com.springbootredis.constant;

/**
 * Redis Key 常量统一管理
 * 所有 Key 前缀集中定义，规范命名，便于维护和检索
 *
 * 命名规范：业务模块:功能:标识符
 * 例如：cache:user:1001  /  rank:game:score  /  lock:order:pay
 */
public class RedisKeys {

    // ── 1. 缓存（Cache）────────────────────────────────────
    /** 用户信息缓存，后拼 userId */
    public static final String CACHE_USER         = "cache:user:";
    /** 商品信息缓存，后拼 productId */
    public static final String CACHE_PRODUCT      = "cache:product:";
    /** 热点文章缓存，后拼 articleId */
    public static final String CACHE_ARTICLE      = "cache:article:";

    // ── 2. 计数器（Counter）────────────────────────────────
    /** 文章阅读数，后拼 articleId */
    public static final String COUNTER_VIEW       = "counter:view:";
    /** 用户点赞数，后拼 userId */
    public static final String COUNTER_LIKE       = "counter:like:";
    /** 网站全局 PV */
    public static final String COUNTER_PV         = "counter:pv";
    /** 接口调用次数，后拼 apiName */
    public static final String COUNTER_API        = "counter:api:";

    // ── 3. 分布式锁（Lock）────────────────────────────────
    /** 支付锁，防止重复支付，后拼 orderId */
    public static final String LOCK_PAY           = "lock:pay:";
    /** 库存锁，后拼 itemId */
    public static final String LOCK_STOCK         = "lock:stock:";
    /** 通用业务锁，后拼 bizKey */
    public static final String LOCK_BIZ           = "lock:biz:";

    // ── 4. 限流（RateLimit）────────────────────────────────
    /** 接口限流，后拼 userId:apiPath */
    public static final String RATE_LIMIT         = "rate:limit:";
    /** IP 限流，后拼 ip */
    public static final String RATE_LIMIT_IP      = "rate:ip:";
    /** 滑动窗口限流，后拼 userId */
    public static final String RATE_SLIDING       = "rate:sliding:";

    // ── 5. 排行榜（Rank / Leaderboard）────────────────────
    /** 游戏积分排行榜 */
    public static final String RANK_GAME          = "rank:game:score";
    /** 销售额排行榜 */
    public static final String RANK_SALES         = "rank:sales:monthly";
    /** 热搜词排行榜 */
    public static final String RANK_HOT_SEARCH    = "rank:search:hot";

    // ── 6. 签到（CheckIn / Bitmap）────────────────────────
    /** 用户签到位图，后拼 userId:year-month，如 sign:user:1001:2024-01 */
    public static final String SIGN_USER          = "sign:user:";
    /** 活跃用户位图，后拼 date，如 sign:active:20240101 */
    public static final String SIGN_ACTIVE        = "sign:active:";

    // ── 7. 布隆过滤器（Bloom Filter）──────────────────────
    /** 用户注册邮箱去重布隆过滤器 */
    public static final String BLOOM_EMAIL        = "bloom:email";
    /** 商品 ID 布隆过滤器（防缓存穿透） */
    public static final String BLOOM_PRODUCT_ID   = "bloom:product:id";
    /** 已处理请求 ID（幂等去重） */
    public static final String BLOOM_REQUEST_ID   = "bloom:request:id";

    // ── 8. 地理位置（Geo）─────────────────────────────────
    /** 骑手/司机实时位置 */
    public static final String GEO_DRIVER         = "geo:driver:location";
    /** 附近门店位置 */
    public static final String GEO_STORE          = "geo:store:location";
    /** 共享单车位置 */
    public static final String GEO_BIKE           = "geo:bike:location";

    // ── 9. 实时数据（Stream / 发布订阅）──────────────────
    /** 实时消息 Stream */
    public static final String STREAM_MSG         = "stream:realtime:msg";
    /** 发布订阅频道：系统通知 */
    public static final String CHANNEL_NOTIFY     = "channel:system:notify";
    /** 发布订阅频道：聊天室 */
    public static final String CHANNEL_CHAT       = "channel:chat:room:";

    // ── 10. Lua 脚本场景（原子操作）──────────────────────
    /** 库存扣减（Lua 保证原子性），后拼 itemId */
    public static final String LUA_STOCK          = "lua:stock:";
    /** 积分兑换（Lua 原子检查余额并扣减），后拼 userId */
    public static final String LUA_POINTS         = "lua:points:";

    // ── 11. 分布式唯一 ID（Unique ID）────────────────────
    /** 订单 ID 序列，后拼 date */
    public static final String UID_ORDER          = "uid:order:";
    /** 用户 ID 序列 */
    public static final String UID_USER           = "uid:user";
    /** 通用业务 ID 序列，后拼 bizType */
    public static final String UID_BIZ            = "uid:biz:";

    // ── 12. Session / Token ───────────────────────────────
    /** 用户登录 Token，后拼 token */
    public static final String SESSION_TOKEN      = "session:token:";
    /** 验证码，后拼 phone/email */
    public static final String SESSION_CAPTCHA    = "session:captcha:";

    // ── 13. 队列（List 模拟队列）──────────────────────────
    /** 任务队列 */
    public static final String QUEUE_TASK         = "queue:task:normal";
    /** 延迟任务队列（ZSet 实现） */
    public static final String QUEUE_DELAY        = "queue:task:delay";
    /** 死信队列 */
    public static final String QUEUE_DEAD         = "queue:task:dead";

    // ── 14. 购物车（Hash）────────────────────────────────
    /** 购物车，后拼 userId */
    public static final String CART_USER          = "cart:user:";

    // ── 15. 数据持久化快照标记 ────────────────────────────
    /** 最后一次 RDB 快照时间 */
    public static final String PERSIST_LAST_SAVE  = "persist:last:save";

    private RedisKeys() {}
}