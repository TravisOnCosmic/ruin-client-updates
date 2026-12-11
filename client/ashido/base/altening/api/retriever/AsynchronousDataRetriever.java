package client.ashido.base.altening.api.retriever;

import client.ashido.base.altening.api.TheAlteningException;
import client.ashido.base.altening.api.response.Account;
import client.ashido.base.altening.api.response.License;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public class AsynchronousDataRetriever extends BasicDataRetriever {

    public AsynchronousDataRetriever(String apiKey) {
        super(apiKey);
    }

    public CompletableFuture<License> getLicenseDataAsync() {
        return completeTask(BasicDataRetriever::getLicense);
    }

    public CompletableFuture<Account> getAccountDataAsync() {
        return completeTask(BasicDataRetriever::getAccount);
    }

    public CompletableFuture<Boolean> isPrivateAsync(String token) {
        return completeTask(dr -> dr.isPrivate(token));
    }

    public CompletableFuture<Boolean> isFavoriteAsync(String token) {
        return completeTask(dr -> dr.isFavorite(token));
    }

    public CompletableFuture<List<Account>> getPrivatedAccountsAsync() {
        return completeTask(BasicDataRetriever::getPrivatedAccounts);
    }

    public CompletableFuture<List<Account>> getFavoritedAccountsAsync() {
        return completeTask(BasicDataRetriever::getFavoriteAccounts);
    }

    private <T> CompletableFuture<T> completeTask(Function<BasicDataRetriever, T> function) {
        CompletableFuture<T> returnValue = new CompletableFuture<>();
        try {
            returnValue.complete(function.apply(this));
        } catch (TheAlteningException exception) {
            returnValue.completeExceptionally(exception);
        }

        return returnValue;
    }
}