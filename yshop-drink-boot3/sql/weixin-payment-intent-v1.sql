-- 微信支付意向。out_trade_no 只由这张表分配。
-- 顾客订单和火锅账单是同一网关的两个对账对象，不各建一张支付单。
-- 两家店这一轮共用一套商户配置，这张表不保存商户密钥。
-- 可以重复执行。表已经存在时被 IF NOT EXISTS 跳过。
-- 这是文本脚本。不要在本变更里对任何环境执行，尤其不要对生产库执行。

CREATE TABLE IF NOT EXISTS `yshop_payment_intent` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'id',
  `out_trade_no` varchar(32) NOT NULL COMMENT '商户单号。只由本表分配',
  `target_type` varchar(16) NOT NULL COMMENT 'ORDER 或 HOTPOT',
  `target_id` varchar(64) NOT NULL COMMENT '订单号或开台 id',
  `shop_id` bigint NOT NULL COMMENT '门店。不用于挑选商户',
  `amount_fen` int NOT NULL COMMENT '预下单金额，分',
  `pay_type` varchar(16) NOT NULL COMMENT 'weixin',
  `details_id` varchar(32) NOT NULL COMMENT 'wx_miniapp、wx_wechat 或 wx_h5',
  `trade_type` varchar(16) NOT NULL COMMENT '给支付页的 trade_type',
  `status` varchar(16) NOT NULL COMMENT 'PREORDERED 或 RECONCILED',
  `transaction_id` varchar(64) NULL DEFAULT NULL COMMENT '渠道通知号。对账成功后才写',
  `creator` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_intent_out_trade_no` (`out_trade_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='微信支付意向';
