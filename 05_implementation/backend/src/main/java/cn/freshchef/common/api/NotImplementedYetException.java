package cn.freshchef.common.api;

/**
 * 骨架占位：尚未实现的服务方法或接口。实现者删除对应的 throw 即可。
 * 全局异常处理器将其转换为 HTTP 501，便于联调时一眼看出哪些接口还没做。
 */
public class NotImplementedYetException extends RuntimeException {

    public NotImplementedYetException(String what) {
        super("尚未实现：" + what);
    }
}
