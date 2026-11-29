package co.yixiang.yshop.module.pay.weixin;

/**
 * 同一网关的一个对账对象。订单和火锅账单各有一个实现，不各做一套预下单。
 */
public interface WeixinSettlement {

    boolean supports(String targetType);

    /**
     * @return 对账成功，或这次通知是已经入账的重放
     */
    boolean reconcile(String targetId, int amountFen, String notifyKey);

}
