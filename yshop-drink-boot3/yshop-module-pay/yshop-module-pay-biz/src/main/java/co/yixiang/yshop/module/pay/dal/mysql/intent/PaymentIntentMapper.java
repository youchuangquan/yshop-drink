package co.yixiang.yshop.module.pay.dal.mysql.intent;

import co.yixiang.yshop.framework.mybatis.core.mapper.BaseMapperX;
import co.yixiang.yshop.module.pay.dal.dataobject.intent.PaymentIntentDO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PaymentIntentMapper extends BaseMapperX<PaymentIntentDO> {

    @Select("select id, out_trade_no, target_type, target_id, shop_id, amount_fen, pay_type, details_id, trade_type, status, transaction_id from yshop_payment_intent where deleted = 0 and out_trade_no = #{outTradeNo} limit 1")
    PaymentIntentDO selectByOutTradeNo(@Param("outTradeNo") String outTradeNo);

    @Update("update yshop_payment_intent set status = 'RECONCILED', transaction_id = #{transactionId} where deleted = 0 and out_trade_no = #{outTradeNo} and status = 'PREORDERED'")
    int markReconciled(@Param("outTradeNo") String outTradeNo, @Param("transactionId") String transactionId);

}
