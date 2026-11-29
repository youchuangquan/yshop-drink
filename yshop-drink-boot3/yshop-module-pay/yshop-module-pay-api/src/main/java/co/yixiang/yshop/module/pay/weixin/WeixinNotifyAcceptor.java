package co.yixiang.yshop.module.pay.weixin;

/**
 * 微信通知的唯一入账入口。回答成功只由这里的返回值决定。
 */
public interface WeixinNotifyAcceptor {

    boolean accept(String callbackDetailsId, boolean signatureValid, boolean resultSuccess, String outTradeNo,
                   String transactionId, int amountFen);

}
