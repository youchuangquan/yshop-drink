-- 已经执行过 hotpot-v1.sql、但开台还没有 paid 的库，可以重复执行。
-- 新库直接执行更新后的 hotpot-v1.sql 即可，不必再跑本文件。
-- paid 默认 0。只有微信对账成功后才写成 1。应付为 0 的释放不是已付，仍保持 0。
-- 这是文本脚本。不要在本变更里对任何环境执行，尤其不要对生产库执行。
-- 列已经存在时，语句变成 DO 0，不再 ALTER。

SET @hotpot_session_paid_missing := (
  SELECT IF(COUNT(*) = 0, 1, 0)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'yshop_hotpot_session'
    AND COLUMN_NAME = 'paid'
);
SET @hotpot_session_paid_sql := IF(@hotpot_session_paid_missing = 1,
  'ALTER TABLE `yshop_hotpot_session` ADD COLUMN `paid` tinyint NOT NULL DEFAULT ''0'' COMMENT ''1 表示微信对账已入账。应付为 0 的释放不是已付'' AFTER `payable_fen`',
  'DO 0');
PREPARE hotpot_session_paid_stmt FROM @hotpot_session_paid_sql;
EXECUTE hotpot_session_paid_stmt;
DEALLOCATE PREPARE hotpot_session_paid_stmt;
