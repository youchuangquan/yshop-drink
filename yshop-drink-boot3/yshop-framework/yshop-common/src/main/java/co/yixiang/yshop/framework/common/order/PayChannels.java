package co.yixiang.yshop.framework.common.order;

/**
 * 余额和现金是本系统里已经发生的结算，可以入账一次。
 * 微信只有在 {@link WeixinPayGate} 报告接通之后才是可入账渠道。支付宝仍不入账。
 */
public final class PayChannels {

    private PayChannels() {
    }

    public static boolean settles(String payType) {
        if ("weixin".equals(payType)) {
            return WeixinPayGate.connected();
        }
        return "yue".equals(payType) || "cash".equals(payType);
    }

    /**
     * 余额、现金没有渠道通知号，用支付方式和订单号拼一个稳定键。
     * 微信通知号只来自渠道，这里不编。支付宝也不编。
     */
    public static String localNotifyKey(String payType, String orderId) {
        if ((!"yue".equals(payType) && !"cash".equals(payType)) || orderId == null || orderId.trim().isEmpty()) {
            return null;
        }
        return payType + "-" + orderId.trim();
    }

}
