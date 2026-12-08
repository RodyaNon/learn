幻读的极端场景

事务1：
```sql
USE learn;
CREATE TABLE IF NOT EXISTS trx_test (
   id  INT         NOT NULL PRIMARY KEY,
   val VARCHAR(64) NOT NULL
);

INSERT INTO trx_test (id, val) VALUES
   (1, '[old] a'),
   (2, '[old] b'),
   (3, '[old] c');

/** ---------------------------- STEP 1 --------------------------- **/
SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;    -- [可重复读]
-- SET SESSION TRANSACTION ISOLATION LEVEL SERIALIZABLE;     -- [串行化] 本质是
BEGIN;                                                      -- 开启事务

SELECT * FROM trx_test WHERE id = 1; -- 默认情况下，MVCC 快照在第一次 SELECT 时创建

/** ---------------------------- STEP 3 --------------------------- **/
-- 以下命令请依次执行查看结果
SELECT * FROM trx_test;
SELECT COUNT(*) FROM trx_test;
SELECT * FROM trx_test FOR UPDATE;        
SELECT COUNT(*) FROM trx_test FOR UPDATE; 

COMMIT;

DROP TABLE trx_test;
```
事务2：
```sql
/** ---------------------------- STEP 2 --------------------------- **/
use learn;

SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;    -- [可重复读]
-- SET SESSION TRANSACTION ISOLATION LEVEL SERIALIZABLE;     -- [串行化]
BEGIN;

INSERT INTO trx_test (id, val) VALUES (4, '[new] d-insert');
UPDATE trx_test SET val = '[new] e-update' WHERE id = 4;
COMMIT;  
```

结果： repeatable read 两个当前读发生幻读，serializable 4个语句全部幻读。

首先 rr 比较老生常谈，因为普通select本质是快照读，只有for update 当前读利用x锁才会真正排他并去锁住间隙。且问题出在当使用x锁时mvcc的逻辑就不会触发，也就是不会去看快照读，自然就发生幻读。

其次，serializable 串行化我认为是一个翻译错误，able词根应该翻译为 可串行化，serializable 在普通select后加了 for share，也就是s锁，但还是上面那个逻辑，只要触发了锁，那mysql就不会去走mvcc逻辑，也就自然四个select都发生了幻读。原文如下：`This level is like REPEATABLE READ, but InnoDB implicitly converts all plain SELECT statements to SELECT ... FOR SHARE if autocommit is disabled`。

serializable 这个奇怪的现象要结合mvcc和锁机制设计整体看， 打个抽象的比方，事务1开启说我要改城门篓子,事务2开启说我要改胯骨肘子,事务1说我要改胯骨肘子。最后serializable的效果是整个事件可以无损看作 事务2 先执行，再执行事务1。也就是可串行化，也就是其不是严格遵守事务开启顺序的串行化，而是将事务可以规约成可接受的串行化。如果要控制顺序，那就去拿锁。

https://dl.acm.org/doi/epdf/10.1145/2043556.2043593