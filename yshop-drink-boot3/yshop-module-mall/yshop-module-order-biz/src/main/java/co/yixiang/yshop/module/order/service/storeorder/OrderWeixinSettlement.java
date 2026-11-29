package co.yixiang.yshop.module.order.service.storeorder;

import co.yixiang.yshop.framework.common.exception.ServiceException;
import co.yixiang.yshop.framework.common.order.WeixinCheckout;
import co.yixiang.yshop.module.order.controller.app.order.vo.AppStoreOrderQueryVo;
import co.yixiang.yshop.module.order.dal.dataobject.paynotice.PayNoticeDO;
import co.yixiang.yshop.module.order.dal.mysql.paynotice.PayNoticeMapper;
import co.yixiang.yshop.module.pay.weixin.WeixinSettlement;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import static co.yixiang.yshop.module.order.enums.ErrorCodeConstants.ORDER_PAY_FINISH;

/**
 * 订单只由支付对账标成已付。金额必须仍等于预下单金额。
 */
@Component
public class OrderWeixinSettlement implements WeixinSettlement {

    @Resource
    private AppStoreOrderService appStoreOrderService;
    @Resource
    private PayNoticeMapper payNoticeMapper;

    @Override
    public boolean supports(String targetType) {
        return WeixinCheckout.TARGET_ORDER.equals(targetType);
    }

    @Override
    public boolean reconcile(String targetId, int amountFen, String notifyKey) {
        AppStoreOrderQueryVo order = appStoreOrderService.getOrderInfo(targetId, null);
        if (order == null || order.getPayPrice() == null) {
            return false;
        }
        int fen;
        try {
            fen = WeixinCheckout.yuanToFen(order.getPayPrice());
        } catch (ServiceException ex) {
            return false;
        }
        if (fen != amountFen) {
            return false;
        }
        try {
            appStoreOrderService.paySuccess(targetId, "weixin", notifyKey);
            return true;
        } catch (ServiceException ex) {
            if (!ORDER_PAY_FINISH.getCode().equals(ex.getCode())) {
                return false;
            }
            PayNoticeDO row = payNoticeMapper.selectOne(Wrappers.<PayNoticeDO>lambdaQuery()
                    .eq(PayNoticeDO::getNotifyKey, notifyKey)
                    .last("LIMIT 1"));
            return row != null && "APPLIED".equals(row.getDisposition());
        }
    }

}
