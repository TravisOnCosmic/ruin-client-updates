package client.ashido.base.altening.api;

import client.ashido.base.altening.api.retriever.AsynchronousDataRetriever;
import client.ashido.base.altening.api.retriever.BasicDataRetriever;

public final class TheAltening {

    public static BasicDataRetriever newBasicRetriever(String apiKey) {
        return new BasicDataRetriever(apiKey);
    }

    public static AsynchronousDataRetriever newAsyncRetriever(String apiKey) {
        return new AsynchronousDataRetriever(apiKey);
    }
}