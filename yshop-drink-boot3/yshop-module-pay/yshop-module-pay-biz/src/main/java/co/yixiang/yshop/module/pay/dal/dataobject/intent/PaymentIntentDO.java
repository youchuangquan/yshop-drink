package co.yixiang.yshop.module.pay.dal.dataobject.intent;

import co.yixiang.yshop.framework.mybatis.core.dataobject.BaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 微信支付意向。out_trade_no 只属于这张表。表内没有商户密钥。
 */
@TableName("yshop_payment_intent")
@KeySequence("yshop_payment_intent_seq")
@Data
@EqualsAndHashCode(callSuper = true)
public class PaymentIntentDO extends BaseDO {

    @TableId
    private Long id;

    private String outTradeNo;

    private String targetType;

    private String targetId;

    private Long shopId;

    private Integer amountFen;

    private String payType;

    private String detailsId;

    private String tradeType;

    private String status;

    private String transactionId;

}
