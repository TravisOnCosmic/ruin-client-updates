package client.ashido.base.altening.api.response;

public class Account {

    private String username;

    private String password;

    private String token;

    private boolean limit;

    private AccountDetails info;

    public String getToken() {
        return token;
    }

    public String getPassword() {
        return password;
    }

    public String getUsername() {
        return username;
    }

    public boolean isLimit() {
        return limit;
    }

    public AccountDetails getInfo() {
        return info;
    }

    @Override
    public String toString() {
        return String.format("Account[%s:%s:%s:%s]", token, username, password, limit);
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Account)) {
            return false;
        }

        Account other = (Account) obj;
        return other.getUsername().equals(username) && other.getToken().equals(token);
    }
}