package com.example.mq.mqserver.core;

public class Router {

    // bindingKey 的构造规则:
    // 1. 数字, 字母, 下划线
    // 2. 使用 . 分割成若干部分
    // 3. 允许存在 * 和 # 作为通配符. 但是通配符只能作为独立的分段.
    public boolean checkBindingKey(String bindingKey) {
        if (bindingKey.isEmpty()) {
            // 空字符串, 也是合法情况. 比如在使用 direct / fanout 交换机的时候, bindingKey 是用不上的.
            return true;
        }
        // 检查字符串中不能存在非法字符
        for (int i = 0; i < bindingKey.length(); i++) {
            char ch = bindingKey.charAt(i);
            if (ch >= 'A' && ch <= 'Z') {
                continue;
            }
            if (ch >= 'a' && ch <= 'z') {
                continue;
            }
            if (ch >= '0' && ch <= '9') {
                continue;
            }
            if (ch == '_' || ch == '.' || ch == '*' || ch == '#') {
                continue;
            }
            return false;
        }
        // 检查 * 或者 # 是否是独立的部分.
        // aaa.*.bbb 合法情况;  aaa.a*.bbb 非法情况.
        String[] words = bindingKey.split("\\.");
        for (String word : words) {
            // 检查 word 长度 > 1 并且包含了 * 或者 # , 就是非法的格式了.
            if (word.length() > 1 && (word.contains("*") || word.contains("#"))) {
                return false;
            }
        }
        // 约定一下, 通配符之间的相邻关系(人为(俺)约定的).
        // 为啥这么约定? 因为前三种相邻的时候, 实现匹配的逻辑会非常繁琐, 同时功能性提升不大~~
        // 1. aaa.#.#.bbb    => 非法
        // 2. aaa.#.*.bbb    => 非法
        // 3. aaa.*.#.bbb    => 非法
        // 4. aaa.*.*.bbb    => 合法
        for (int i = 0; i < words.length - 1; i++) {
            // 连续两个 ##
            if (words[i].equals("#") && words[i + 1].equals("#")) {
                return false;
            }
            // # 连着 *
            if (words[i].equals("#") && words[i + 1].equals("*")) {
                return false;
            }
            // * 连着 #
            if (words[i].equals("*") && words[i + 1].equals("#")) {
                return false;
            }
        }
        return true;
    }

    public boolean checkRoutingKey(String routingKey) {
        if (routingKey.length() == 0) {
            //空字符串. 合法的情况. 比如在使用fanout 交换机的的实话, routingKey 是用不上的, 就可以设为""
            return true;
        }
        for (int i = 0; i < routingKey.length(); i++) {
            char ch = routingKey.charAt(i);
            //判断该字符是否是大写字母
            if (ch >= 'A' && ch <= 'Z') {
                continue;
            }
            //判断该字符是否是小写字母
            if (ch >= 'a' && ch <= 'z') {
                continue;
            }
            //判断该字符是否是数字
            if (ch >= '0' && ch <= '9') {
                continue;
            }
            if (ch == '_' || ch == '.') {
                continue;
            }
            //该字符, 不是上述任何一种合法的情况, 就直接返回false
            return false;
        }
        //把每个字符都检查过, 没有遇到非法的情况. 此时直接返回true
        return true;
    }


    public boolean route(ExchangeType exchangeType, Binding binding, Message message) {
        //根据不同的exchangeType 使用不同的判定转发规则.
        if (exchangeType == ExchangeType.FANOUT) {
            //如果是FANOUT 类型, 则该交换机绑定的所有队列都需要转发
            return true;
        } else if (exchangeType == exchangeType.TOPIC) {
            //如果是TOPIC 类型, 则该交换机上绑定的所有队列都需要转发
            return routeTopic(binding, message);
        } else {
            throw new RuntimeException("[Router]交换机类型非法! exchangeType = " + exchangeType);
        }
    }

    // [测试用例]
    // binding key          routing key         result
    // aaa                  aaa                 true
    // aaa.bbb              aaa.bbb             true
    // aaa.bbb              aaa.bbb.ccc         false
    // aaa.bbb              aaa.ccc             false
    // aaa.bbb.ccc          aaa.bbb.ccc         true
    // aaa.*                aaa.bbb             true
    // aaa.*.bbb            aaa.bbb.ccc         false
    // *.aaa.bbb            aaa.bbb             false
    // #                    aaa.bbb.ccc         true
    // aaa.#                aaa.bbb             true
    // aaa.#                aaa.bbb.ccc         true
    // aaa.#.ccc            aaa.ccc             true
    // aaa.#.ccc            aaa.bbb.ccc         true
    // aaa.#.ccc            aaa.aaa.bbb.ccc     true
    // #.ccc                ccc                 true
    // #.ccc                aaa.bbb.ccc         true

    private boolean routeTopic(Binding binding, Message message) {
        //先把这两个key 进行分割
        String[] bindingTokens = binding.getBindingKey().split("\\.");
        String[] routingTokens = message.getRoutingKey().split("\\.");

        //引入两个下标, 指向上述两个数组. 初始情况下都为0
        int bindingIndex = 0;
        int routingIndex = 0;
        //此处使用while 更合适, 每次循环, 下标不一定就是+1, 不适合使用for
        while (bindingIndex < bindingTokens.length && routingIndex < routingTokens.length) {
            if (bindingTokens[bindingIndex].equals("*")) {
                //如果遇到 *, 直接进入下一轮. * 可以匹配到任意一个部分!
                bindingIndex++;
                routingIndex++;
                continue;
            } else if (bindingTokens[bindingIndex].equals("#")) {
                //如果遇到 #,需要先看看有没有下一个位置.
                bindingIndex++;
                if (bindingIndex == bindingTokens.length) {
                    //[情况三]该# 后面没东西了, 说明此时一定匹配成功!
                    return true;
                }
                //[情况四] # 后面还有东西, 拿着这个内容, 去routingKey 中往后找, 找到对应的位置.
                //findNextMatch 这个方法用来查找该部分在 routingKey 的位置. 返回该下标. 没找到, 就返回-1
                routingIndex = findNextMatch(routingTokens, routingIndex, bindingTokens[bindingIndex]);
                if (routingIndex == -1) {
                    //没找到匹配的结果,. 匹配失败
                    return false;
                }
                // 找到的匹配的情况, 继续往后皮匹配
                bindingIndex++;
                routingIndex++;
            } else {
                //[情况一]如果遇到普通的字符串, 要求两边的内容哦是一样的.
                if (!bindingTokens[bindingIndex].equals(routingTokens[routingIndex])) {
                    //如果两边的内容不一样, 那么匹配失败
                    return false;
                }
                bindingIndex++;
                routingIndex++;
            }
        }
        //[情况五]判定是否是双方同时到达末尾
        //比如aaa.bbb.cc 和 aaa.bbb 是要匹配失败的.
        if (bindingIndex == bindingTokens.length && routingIndex == routingTokens.length) {
            return true;
        }
        return false;
    }

    private int findNextMatch(String[] routingTokens, int routingIndex, String bindingToken) {
        for (int i = routingIndex; i < routingTokens.length; i++) {
            if (routingTokens[i].equals(bindingToken)) {
                return i;
            }
        }
        return -1;
    }
}