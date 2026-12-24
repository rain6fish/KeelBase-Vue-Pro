package cn.iocoder.yudao.module.pay.enums;

/**
 * Pay 模块的操作日志常量
 *
 * Operation-log constants for the pay module.
 */
public interface LogRecordConstants {

    // ======================= PAY_WALLET 钱包 =======================

    String PAY_WALLET_TYPE = "PAY 钱包";
    String PAY_WALLET_UPDATE_BALANCE_SUB_TYPE = "管理员调整钱包余额";
    String PAY_WALLET_UPDATE_BALANCE_SUCCESS = "管理员将钱包【{{#walletId}}】的余额{{#direction}} {{#amount}} 分（变动值 {{#price}} 分），变动后余额 {{#afterBalance}} 分";

    // ======================= PAY_WALLET_RECHARGE 钱包充值 =======================

    String PAY_WALLET_RECHARGE_TYPE = "PAY 钱包充值";
    String PAY_WALLET_RECHARGE_REFUND_SUB_TYPE = "发起钱包充值退款";
    String PAY_WALLET_RECHARGE_REFUND_SUCCESS = "对钱包充值单【{{#id}}】发起退款，退款支付金额 {{#refundPrice}} 分，冻结钱包余额 {{#freezePrice}} 分（钱包余额减少）";
    String PAY_WALLET_RECHARGE_CREATE_SUB_TYPE = "创建钱包充值单";
    String PAY_WALLET_RECHARGE_CREATE_SUCCESS = "创建了钱包充值单【{{#recharge.id}}】，支付 {{#recharge.payPrice}} 分，赠送 {{#recharge.bonusPrice}} 分，钱包【{{#recharge.walletId}}】";

    // ======================= PAY_DEMO_WITHDRAW 示例提现 =======================

    String PAY_DEMO_WITHDRAW_TYPE = "PAY 示例提现";
    String PAY_DEMO_WITHDRAW_CREATE_SUB_TYPE = "创建示例提现单";
    String PAY_DEMO_WITHDRAW_CREATE_SUCCESS = "创建了示例提现单【{{#withdraw.id}}】，金额 {{#withdraw.price}} 分";
    String PAY_DEMO_WITHDRAW_TRANSFER_SUB_TYPE = "示例提现单转账";
    String PAY_DEMO_WITHDRAW_TRANSFER_SUCCESS = "对示例提现单【{{#id}}】发起转账，金额 {{#price}} 分（转出）";

    // ======================= PAY_DEMO_ORDER 示例订单 =======================

    String PAY_DEMO_ORDER_TYPE = "PAY 示例订单";
    String PAY_DEMO_ORDER_CREATE_SUB_TYPE = "创建示例订单";
    String PAY_DEMO_ORDER_CREATE_SUCCESS = "创建了示例订单【{{#demoOrder.id}}】，商品【{{#demoOrder.spuName}}】，金额 {{#demoOrder.price}} 分";
    String PAY_DEMO_ORDER_REFUND_SUB_TYPE = "发起示例订单退款";
    String PAY_DEMO_ORDER_REFUND_SUCCESS = "对示例订单【{{#id}}】发起退款，金额 {{#refundPrice}} 分（退回）";

    // ======================= PAY_APP 支付应用 =======================

    String PAY_APP_TYPE = "PAY 支付应用";
    String PAY_APP_CREATE_SUB_TYPE = "创建支付应用";
    String PAY_APP_CREATE_SUCCESS = "创建了支付应用【{{#createReqVO.name}}】（appKey {{#createReqVO.appKey}}，编号 {{#newId}}）";
    String PAY_APP_UPDATE_SUB_TYPE = "更新支付应用";
    String PAY_APP_UPDATE_SUCCESS = "更新了支付应用【{{#updateReqVO.name}}】（appKey {{#updateReqVO.appKey}}，编号 {{#updateReqVO.id}}）";
    String PAY_APP_UPDATE_STATUS_SUB_TYPE = "更新支付应用状态";
    String PAY_APP_UPDATE_STATUS_SUCCESS = "把支付应用【{{#appName}}】的状态从 {{#oldStatus}} 改为 {{#newStatus}}（编号 {{#id}}）";
    String PAY_APP_DELETE_SUB_TYPE = "删除支付应用";
    String PAY_APP_DELETE_SUCCESS = "删除了支付应用【{{#appName}}】（编号 {{#id}}）";

    // ======================= PAY_CHANNEL 支付渠道 =======================

    String PAY_CHANNEL_TYPE = "PAY 支付渠道";
    String PAY_CHANNEL_CREATE_SUB_TYPE = "创建支付渠道";
    String PAY_CHANNEL_CREATE_SUCCESS = "创建了支付渠道【{{#reqVO.code}}】（应用 {{#reqVO.appId}}，编号 {{#newId}}）";
    String PAY_CHANNEL_UPDATE_SUB_TYPE = "更新支付渠道";
    String PAY_CHANNEL_UPDATE_SUCCESS = "更新了支付渠道【{{#channelCode}}】（编号 {{#updateReqVO.id}}）";
    String PAY_CHANNEL_DELETE_SUB_TYPE = "删除支付渠道";
    String PAY_CHANNEL_DELETE_SUCCESS = "删除了支付渠道【{{#channelCode}}】（编号 {{#id}}）";

    // ======================= PAY_WALLET_RECHARGE_PACKAGE 充值套餐 =======================

    String PAY_WALLET_RECHARGE_PACKAGE_TYPE = "PAY 充值套餐";
    String PAY_WALLET_RECHARGE_PACKAGE_CREATE_SUB_TYPE = "创建充值套餐";
    String PAY_WALLET_RECHARGE_PACKAGE_CREATE_SUCCESS = "创建了充值套餐【{{#createReqVO.name}}】（支付 {{#createReqVO.payPrice}} 分、赠送 {{#createReqVO.bonusPrice}} 分，编号 {{#newId}}）";
    String PAY_WALLET_RECHARGE_PACKAGE_UPDATE_SUB_TYPE = "更新充值套餐";
    String PAY_WALLET_RECHARGE_PACKAGE_UPDATE_SUCCESS = "更新了充值套餐【{{#updateReqVO.name}}】（支付 {{#updateReqVO.payPrice}} 分、赠送 {{#updateReqVO.bonusPrice}} 分，编号 {{#updateReqVO.id}}）";
    String PAY_WALLET_RECHARGE_PACKAGE_DELETE_SUB_TYPE = "删除充值套餐";
    String PAY_WALLET_RECHARGE_PACKAGE_DELETE_SUCCESS = "删除了充值套餐【{{#packageName}}】（编号 {{#id}}）";

    // ======================= PAY_ORDER 支付单 =======================

    String PAY_ORDER_TYPE = "PAY 支付单";
    String PAY_ORDER_SUBMIT_SUB_TYPE = "提交支付单";
    String PAY_ORDER_SUBMIT_SUCCESS = "提交了支付单【{{#reqVO.id}}】的支付，渠道为 {{#reqVO.channelCode}}";

}
