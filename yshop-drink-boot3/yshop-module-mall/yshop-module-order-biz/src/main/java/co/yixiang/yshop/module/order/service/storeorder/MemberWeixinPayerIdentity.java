package co.yixiang.yshop.module.order.service.storeorder;

import co.yixiang.yshop.framework.common.order.WeixinPayGate;
import co.yixiang.yshop.module.member.dal.dataobject.user.MemberUserDO;
import co.yixiang.yshop.module.member.service.user.MemberUserService;
import co.yixiang.yshop.module.pay.weixin.WeixinPayerIdentity;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 小程序用小程序身份，公众号用公众号身份。不把身份写进日志。
 */
@Component
public class MemberWeixinPayerIdentity implements WeixinPayerIdentity {

    @Resource
    private MemberUserService memberUserService;

    @Override
    public String openid(long uid, String detailsId) {
        if (uid <= 0 || detailsId == null) {
            return null;
        }
        MemberUserDO user = memberUserService.getUser(uid);
        if (user == null) {
            return null;
        }
        if (WeixinPayGate.DETAILS_MINIAPP.equals(detailsId)) {
            return user.getRoutineOpenid();
        }
        if (WeixinPayGate.DETAILS_WECHAT.equals(detailsId)) {
            return user.getOpenid();
        }
        return null;
    }

}
