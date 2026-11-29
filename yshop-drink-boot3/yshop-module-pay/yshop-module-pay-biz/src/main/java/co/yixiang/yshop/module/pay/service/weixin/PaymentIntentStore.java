package co.yixiang.yshop.module.pay.service.weixin;

import co.yixiang.yshop.framework.common.order.WeixinCheckout;
import co.yixiang.yshop.module.pay.dal.dataobject.intent.PaymentIntentDO;
import co.yixiang.yshop.module.pay.dal.mysql.intent.PaymentIntentMapper;
import jakarta.annotation.Resource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import static co.yixiang.yshop.framework.common.exception.enums.GlobalErrorCodeConstants.BAD_REQUEST;
import static co.yixiang.yshop.framework.common.exception.util.ServiceExceptionUtil.exception0;
import static co.yixiang.yshop.framework.common.order.WeixinPayGate.MISSING_ACCESS;

@Component
public class PaymentIntentStore implements WeixinCheckout.IntentStore {

    @Resource
    private PaymentIntentMapper paymentIntentMapper;

    @Override
    public void insert(WeixinCheckout.Intent intent) {
        PaymentIntentDO row = new PaymentIntentDO();
        row.setOutTradeNo(intent.outTradeNo);
        row.setTargetType(intent.targetType);
        row.setTargetId(intent.targetId);
        row.setShopId(intent.shopId);
        row.setAmountFen(intent.amountFen);
        row.setPayType(intent.payType);
        row.setDetailsId(intent.detailsId);
        row.setTradeType(intent.tradeType);
        row.setStatus(intent.status);
        try {
            paymentIntentMapper.insert(row);
        } catch (DuplicateKeyException ex) {
            throw exception0(BAD_REQUEST.getCode(), MISSING_ACCESS);
        }
    }

    @Override
    public WeixinCheckout.Intent find(String outTradeNo) {
        PaymentIntentDO row = paymentIntentMapper.selectByOutTradeNo(outTradeNo);
        if (row == null || row.getOutTradeNo() == null || row.getAmountFen() == null) {
            return null;
        }
        return new WeixinCheckout.Intent(row.getOutTradeNo(), row.getTargetType(), row.getTargetId(),
                row.getShopId() == null ? 0L : row.getShopId(), row.getAmountFen(), row.getPayType(),
                row.getDetailsId(), row.getTradeType(), row.getStatus(), row.getTransactionId());
    }

    @Override
    public boolean markReconciled(String outTradeNo, String transactionId) {
        return paymentIntentMapper.markReconciled(outTradeNo, transactionId) == 1;
    }

}
