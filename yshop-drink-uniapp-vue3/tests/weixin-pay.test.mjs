import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import {
  ALIPAY_CLOSED,
  weixinFrom,
  orderWeixinBody,
  alipayAttempt,
  preorderLaunch,
  paymentCallbackResult,
} from '../utils/weixin-pay.js'
import {
  hotpotCheckoutKind,
  hotpotWeixinBody,
  presentBill,
  showHotpotCheckout,
} from '../utils/hotpot.js'

const root = new URL('..', import.meta.url)

function source(path) {
  return readFileSync(new URL(path, root), 'utf8')
}

test('weixin preorder body is chosen from from and never carries detailsId', () => {
  assert.equal(weixinFrom({ h5: false, insideWeixin: false }), 'routine')
  assert.equal(weixinFrom({ h5: true, insideWeixin: false }), 'h5')
  assert.equal(weixinFrom({ h5: true, insideWeixin: true }), 'wechat')
  const body = orderWeixinBody('S1', 3, 'h5')
  assert.deepEqual(body, { uni: 'S1', shopId: 3, from: 'h5', paytype: 'weixin' })
  assert.equal('detailsId' in body, false)
  assert.equal(orderWeixinBody('S1', 3, 'ali_h5'), null)
})

test('alipay stays closed and a wechat callback cannot mark an order paid', () => {
  const closed = alipayAttempt()
  assert.equal(closed.start, false)
  assert.equal(closed.paid, false)
  assert.equal(closed.message, ALIPAY_CLOSED)
  assert.deepEqual(preorderLaunch(null), { launch: false, paid: false })
  assert.equal(preorderLaunch({ trade_type: 'MWEB', data: 'https://fixture.example/mweb' }).paid, false)
  assert.equal(preorderLaunch({ trade_type: 'JSAPI', data: { timeStamp: '1' } }).paid, false)
  assert.equal(preorderLaunch({ trade_type: 'W-JSAPI', data: { timeStamp: '1' } }).launch, true)
  assert.equal(paymentCallbackResult(true, null).paid, false)
  assert.equal(paymentCallbackResult(true, { paid: 0 }).paid, false)
  assert.equal(paymentCallbackResult(false, { paid: 0 }).paid, false)
  assert.equal(paymentCallbackResult(true, { paid: 1 }).paid, true)
  assert.equal(paymentCallbackResult(false, { paid: 1 }).paid, true)
})

test('a hotpot bill above zero uses session pay and a paid reload hides checkout', () => {
  const open = presentBill({
    sessionId: 15,
    version: 2,
    payableFen: 1800,
    status: 'OPEN',
    paid: false,
    zeroPayReleased: false,
  })
  assert.equal(hotpotCheckoutKind(open), 'weixin')
  assert.equal(showHotpotCheckout(open), true)
  const pay = hotpotWeixinBody(3, 'A1', 'routine')
  assert.deepEqual(pay, { shopId: 3, signCode: 'A1', from: 'routine' })
  assert.equal('detailsId' in pay, false)
  assert.equal(hotpotWeixinBody(3, 'A1', 'alipay'), null)

  const paid = presentBill({
    sessionId: 15,
    version: 2,
    payableFen: 1800,
    status: 'RELEASED',
    paid: true,
    zeroPayReleased: false,
  })
  assert.equal(paid.paid, true)
  assert.equal(hotpotCheckoutKind(paid), 'none')
  assert.equal(showHotpotCheckout(paid), false)

  const zero = presentBill({
    sessionId: 15,
    version: 2,
    payableFen: 0,
    status: 'RELEASED',
    paid: false,
    zeroPayReleased: true,
  })
  assert.equal(zero.paid, false)
  assert.equal(zero.zeroPayReleased, true)
  assert.equal(hotpotCheckoutKind(zero), 'settle')
  assert.equal(showHotpotCheckout(zero), true)
})

test('the pay page keeps payUnify for weixin, closes alipay, and reads the server before success', () => {
  const pay = source('pages-checkout/pay/pay.vue')
  const weixin = pay.slice(pay.indexOf('const weixinPay'), pay.indexOf('const aliPay'))
  const ali = pay.slice(pay.indexOf('const aliPay'))
  const confirm = pay.slice(pay.indexOf('const confirmWeixinPaid'), pay.indexOf('const currentWeixinFrom') > pay.indexOf('const confirmWeixinPaid')
    ? pay.indexOf('const refreshQuote')
    : pay.indexOf('const goToShop'))
  assert.match(weixin, /payUnify\(body\)/)
  assert.equal(weixin.includes('detailsId'), false)
  assert.equal(weixin.includes('switchTab'), false)
  assert.match(pay, /orderDetail\(/)
  assert.ok(confirm.indexOf('orderDetail') < confirm.indexOf('switchTab'))
  assert.match(confirm, /paymentCallbackResult/)
  assert.equal(ali.includes('payUnify'), false)
  assert.equal(ali.includes('forms[0]'), false)
  assert.match(ali, /alipayAttempt/)
  assert.equal(pay.includes('detailsId'), false)
})
