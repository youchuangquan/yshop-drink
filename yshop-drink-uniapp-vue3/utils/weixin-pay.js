/**
 * 顾客微信支付只负责预下单和拉起。
 * 已付只看服务端订单或账单。回调成功本身不是已付。
 * 请求里不带 detailsId。支付宝不发起支付。
 */

export const ALIPAY_CLOSED = '支付宝未接通'

export const ORDER_UNPAID = '订单尚未支付'

export function weixinFrom(env) {
  if (env && env.h5 === true) {
    return env.insideWeixin === true ? 'wechat' : 'h5'
  }
  return 'routine'
}

export function orderWeixinBody(orderId, shopId, from) {
  if (orderId == null || orderId === '' || shopId == null || shopId === '') {
    return null
  }
  if (from !== 'routine' && from !== 'h5' && from !== 'wechat') {
    return null
  }
  return {
    uni: orderId,
    shopId,
    from,
    paytype: 'weixin',
  }
}

export function alipayAttempt() {
  return { start: false, paid: false, message: ALIPAY_CLOSED }
}

export function preorderLaunch(data) {
  if (!data || typeof data !== 'object' || data.trade_type == null || data.data == null || data.data === '') {
    return { launch: false, paid: false }
  }
  if (data.trade_type === 'MWEB' && typeof data.data === 'string') {
    return { launch: true, mode: 'MWEB', url: data.data, paid: false }
  }
  if ((data.trade_type === 'JSAPI' || data.trade_type === 'W-JSAPI') && typeof data.data === 'object') {
    return { launch: true, mode: data.trade_type, paid: false }
  }
  return { launch: false, paid: false }
}

/**
 * 回调是否点了成功，不参与已付判断。只有服务端 paid > 0 才是已付。
 */
export function paymentCallbackResult(callbackOk, serverOrder) {
  const paid = !!(serverOrder && Number(serverOrder.paid) > 0)
  return {
    paid,
    callbackOk: callbackOk === true,
  }
}
