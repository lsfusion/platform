package lsfusion.client.authentication;

import java.util.Base64;

public class UserInfo {
    public String name;
    public boolean savePassword;
    public String password;
    
    public boolean isAnonymous() {
        return this == ANONYMOUS;
    }
    
    public static final UserInfo ANONYMOUS = new UserInfo(null, false, null);

    public UserInfo (String name, boolean savePassword, String password) {
        this.name = name;
        this.savePassword = savePassword;
        this.password = password;
    }

    @Override
    public String toString() {
        String string = this.name + "\t" + savePassword;
        if (savePassword && password != null) {
            string += "\t" + Base64.getUrlEncoder().withoutPadding().encodeToString(password.getBytes()) ;
        }
        return string;
    }

    public UserInfo copy() {
        return new UserInfo(name, savePassword, password);
    }
}