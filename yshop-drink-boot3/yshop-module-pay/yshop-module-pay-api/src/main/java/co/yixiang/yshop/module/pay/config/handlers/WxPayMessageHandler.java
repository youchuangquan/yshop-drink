package co.yixiang.yshop.module.pay.config.handlers;

import co.yixiang.yshop.framework.common.order.WeixinPayGate;
import co.yixiang.yshop.module.pay.weixin.WeixinNotifyAcceptor;
import com.egzosn.pay.common.api.PayMessageHandler;
import com.egzosn.pay.common.api.PayService;
import com.egzosn.pay.common.bean.NoticeParams;
import com.egzosn.pay.common.bean.PayOutMessage;
import com.egzosn.pay.common.exception.PayErrorException;
import com.egzosn.pay.wx.bean.WxPayMessage;
import org.springframework.stereotype.Component;

import jakarta.annotation.Resource;
import java.util.Map;

/**
 * 微信支付回调。签名通过、金额与意向一致，并且对账成功或是已对账意向的重放时，才回答成功。
 * 不把通知体写进日志。
 */
@Component
public class WxPayMessageHandler implements PayMessageHandler<WxPayMessage, PayService> {

    @Resource
    private WeixinNotifyAcceptor weixinNotifyAcceptor;

    @Override
    public PayOutMessage handle(WxPayMessage payMessage, Map<String, Object> context, PayService payService)
            throws PayErrorException {
        Map<String, Object> body = payMessage == null ? null : payMessage.getPayMessage();
        boolean signatureValid = false;
        try {
            signatureValid = body != null && payService.verify(new NoticeParams(body));
        } catch (RuntimeException ex) {
            signatureValid = false;
        }
        String outTradeNo = text(body, "out_trade_no");
        String transactionId = text(body, "transaction_id");
        Integer amountFen = fen(body == null ? null : body.get("total_fee"));
        boolean resultSuccess = body != null && "SUCCESS".equals(text(body, "result_code"));
        boolean accepted = false;
        if (outTradeNo != null && transactionId != null && amountFen != null) {
            try {
                accepted = weixinNotifyAcceptor.accept(WeixinPayGate.callbackDetailsId(), signatureValid,
                        resultSuccess, outTradeNo, transactionId, amountFen);
            } catch (RuntimeException ex) {
                accepted = false;
            }
        }
        if (accepted) {
            return payService.getPayOutMessage("SUCCESS", "成功");
        }
        return payService.getPayOutMessage("FAIL", "失败");
    }

    private static String text(Map<String, Object> body, String key) {
        if (body == null || body.get(key) == null) {
            return null;
        }
        String value = String.valueOf(body.get(key)).trim();
        return value.isEmpty() ? null : value;
    }

    private static Integer fen(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number) {
            return ((Number) raw).intValue();
        }
        try {
            return Integer.valueOf(String.valueOf(raw).trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

}
