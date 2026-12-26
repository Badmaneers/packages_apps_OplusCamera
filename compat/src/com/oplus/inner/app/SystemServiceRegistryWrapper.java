package com.oplus.inner.app;

public class SystemServiceRegistryWrapper {
    public static Object getFetcher(String name) {
        return null;
    }

    public static class CachedServiceFetcherWrapper {
        public static int getCacheIndex(Object fetcher) {
            return -1;
        }
    }

    public static class StaticServiceFetcherWrapper {
        public static void setCachedInstance(Object fetcher, Object instance) {
        }
    }
}
