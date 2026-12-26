package com.oplus.inner.os;

public class IHwBinderWrapper {
    public static class DeathRecipientWrapper {
        public DeathRecipientWrapper() {
        }
    }

    public IHwBinderWrapper(Object binder) {
    }

    public void linkToDeath(DeathRecipientWrapper recipient, long cookie) {
    }
}
