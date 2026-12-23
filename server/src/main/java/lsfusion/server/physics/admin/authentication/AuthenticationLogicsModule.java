package lsfusion.server.physics.admin.authentication;

import lsfusion.base.BaseUtils;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.language.action.LA;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.BaseLogicsModule;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.user.AbstractCustomClass;
import lsfusion.server.logics.classes.user.ConcreteCustomClass;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.authentication.property.CanEvaluateProperty;
import lsfusion.server.physics.admin.authentication.property.CurrentAuthTokenProperty;
import lsfusion.server.physics.admin.authentication.property.CurrentComputerProperty;
import lsfusion.server.physics.admin.authentication.property.CurrentUserProperty;
import org.antlr.runtime.RecognitionException;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;

import static lsfusion.base.BaseUtils.isEmpty;
import static lsfusion.base.BaseUtils.nullTrim;

public class AuthenticationLogicsModule extends ScriptingLogicsModule{
    public ConcreteCustomClass computer;
    public AbstractCustomClass user;
    public ConcreteCustomClass systemUser;
    public ConcreteCustomClass customUser;
    public ConcreteCustomClass colorTheme;

    // OAuth Authorization Server (we issue tokens for external apps).
    // Auth codes (10-min ephemeral) live in app-server JVM memory — see OAuthAuthCodeManager.
    public ConcreteCustomClass oauthClient;
    public ConcreteCustomClass oauthRefreshToken;

    public LP firstNameContact;
    public LP lastNameContact;
    public LP emailContact;
    public LP contactEmail;
    public LP attributes;

    public LP isLockedCustomUser;
    public LP<?> loginCustomUser;
    public LP customUserLogin;
    public LP customUserEmail;
    public LP customUserVerifiedEmail;
    public LP logNameCustomUser;
    public LP sha256PasswordCustomUser;
    public LP calculatedHash;
    public LP currentUser;
    public LP currentUserName;

    public LP currentAuthToken;
    public LP canEvaluate;
    public LP secret;
    public LP resultAuthToken;

    public LP hostnameComputer;
    public LP computerHostname;
    public LP currentComputer;
    public LP hostnameCurrentComputer;

    public LP useLDAP;
    public LP useDefaultAuthentication;
    public LP disableEmailLoginFallback;
    public LP allowOnlyBaseDNUsers;
    public LP useServiceUser;
    public LP serviceUser;
    public LP serviceUserPassword;
    public LP serverLDAP;
    public LP portLDAP;
    public LP baseDNLDAP;
    public LP userDNSuffixLDAP;
    public LP allowOnlyGroupUsers;

    public LP webClientSecret;
    public LP clientCredentials;
    public LP emailVerified;

    // OAuth-server: client registry
    public LP clientIdOAuthClient;
    public LP clientNameOAuthClient;
    public LP redirectURIsOAuthClient;
    public LP trustedOAuthClient;
    public LP createdAtOAuthClient;
    public LP oauthClientByClientId;

    // OAuth-server: long-lived refresh tokens
    public LP tokenOAuthRefreshToken;
    public LP clientOAuthRefreshToken;
    public LP userOAuthRefreshToken;
    public LP expiresAtOAuthRefreshToken;
    public LP revokedAtOAuthRefreshToken;
    public LP oauthRefreshTokenByToken;

    // OAuth-server: tunable expirations (null = use Settings.java default)
    public LP oauthAccessTokenExpiration;
    public LP oauthRefreshTokenExpiration;
    public LP oauthAuthCodeExpiration;

    //OAuth2
    public LP oauth2id;
    public LP oauth2ClientId;
    public LP oauth2ClientSecret;
    public LP oauth2ClientAuthenticationMethod;
    public LP oauth2Scope;
    public LP oauth2AuthorizationUri;
    public LP oauth2TokenUri;
    public LP oauth2JwkSetUri;
    public LP oauth2UserInfoUri;
    public LP oauth2UserNameAttributeName;
    public LP oauth2ClientName;

    public LP use2FA;
    public LP twoFaExpiry;
    public LP login2FA;

    public LP language;
    public LP country;
    public LP timeZone;
    public LP twoDigitYearStart;
    public LP dateFormat;
    public LP timeFormat;

    public LP clientLanguage;
    public LP clientCountry;
    public LP clientTimeZone;
    public LP clientDateFormat;
    public LP clientTimeFormat;

    public LP defaultLanguage;
    public LP defaultCountry;
    public LP defaultTimezone;
    public LP defaultTwoDigitYearStart;
    public LP defaultDateFormat;
    public LP defaultTimeFormat;

    public LP serverLanguage;
    public LP serverCountry;
    public LP serverTimezone;
    public LP serverTwoDigitYearStart;
    public LP serverDateFormat;
    public LP serverTimeFormat;

    public LP userFontSize;

    public LP storeNavigatorSettingsForComputer;
    public LP clientColorTheme;
    
    public LA deliveredNotificationAction;
    
    public LA<?> syncUsers;

    public AuthenticationLogicsModule(BusinessLogics BL, BaseLogicsModule baseLM) throws IOException {
        super(baseLM, BL, "/system/Authentication.lsf");
    }

    @Override
    public void initMetaAndClasses() throws RecognitionException {
        super.initMetaAndClasses();

        computer = (ConcreteCustomClass) findClass("Computer");
        user = (AbstractCustomClass) findClass("User");
        systemUser = (ConcreteCustomClass) findClass("SystemUser");
        customUser = (ConcreteCustomClass) findClass("CustomUser");
        colorTheme = (ConcreteCustomClass) findClass("ColorTheme");

        oauthClient = (ConcreteCustomClass) findClass("OAuthClient");
        oauthRefreshToken = (ConcreteCustomClass) findClass("OAuthRefreshToken");
    }

    @Override
    public void initMainLogic() throws RecognitionException {
        // Текущий пользователь
        currentUser = addProperty(null, new LP<>(new CurrentUserProperty(user)));
        makePropertyPublic(currentUser, "currentUser");
        currentComputer = addProperty(null, new LP<>(new CurrentComputerProperty(computer)));
        makePropertyPublic(currentComputer, "currentComputer");
        currentAuthToken = addProperty(null, new LP<>(new CurrentAuthTokenProperty()));
        makePropertyPublic(currentAuthToken, "currentAuthToken");
        canEvaluate = addProperty(null, new LP<>(new CanEvaluateProperty()));
        makePropertyPublic(canEvaluate, "canEvaluate");

        super.initMainLogic();

        firstNameContact = findProperty("firstName[Contact]");
        lastNameContact = findProperty("lastName[Contact]");
        emailContact = findProperty("email[Contact]");
        contactEmail = findProperty("contact[STRING[400]]");
        attributes = findProperty("attributes[Contact, STRING]");

        currentUserName = findProperty("currentUserName[]");

        // Компьютер
        hostnameComputer = findProperty("hostname[Computer]");
        computerHostname = findProperty("computer[ISTRING[100]]");
        hostnameCurrentComputer = findProperty("hostnameCurrentComputer[]");

        isLockedCustomUser = findProperty("isLocked[CustomUser]");

        loginCustomUser = findProperty("login[CustomUser]");
        customUserLogin = findProperty("customUserLogin[ISTRING]");
        customUserEmail = findProperty("customUserEmail[ISTRING]");
        customUserVerifiedEmail = findProperty("customUserVerifiedEmail[ISTRING]");
        logNameCustomUser = findProperty("logName[CustomUser]");

        sha256PasswordCustomUser = findProperty("sha256Password[CustomUser]");

        calculatedHash = findProperty("calculatedHash[]");

        secret = findProperty("secret[]");
        resultAuthToken = findProperty("resultAuthToken[]");

        useLDAP = findProperty("useLDAP[]");
        useDefaultAuthentication = findProperty("useDefaultAuthentication[]");
        disableEmailLoginFallback = findProperty("disableEmailLoginFallback[]");
        allowOnlyBaseDNUsers = findProperty("allowOnlyBaseDNUsers[]");
        useServiceUser = findProperty("useServiceUser[]");
        serviceUser = findProperty("serviceUser[]");
        serviceUserPassword = findProperty("serviceUserPassword[]");
        serverLDAP = findProperty("serverLDAP[]");
        portLDAP = findProperty("portLDAP[]");
        baseDNLDAP = findProperty("baseDNLDAP[]");
        userDNSuffixLDAP = findProperty("userDNSuffixLDAP[]");
        allowOnlyGroupUsers = findProperty("allowOnlyGroupUsers[]");

        webClientSecret = findProperty("webClientSecretKey[]");
        clientCredentials = findProperty("clientCredentials[]");
        emailVerified = findProperty("emailVerified[STRING]");

        // OAuth-server lookups
        clientIdOAuthClient = findProperty("clientId[OAuthClient]");
        clientNameOAuthClient = findProperty("clientName[OAuthClient]");
        redirectURIsOAuthClient = findProperty("redirectURIs[OAuthClient]");
        trustedOAuthClient = findProperty("trusted[OAuthClient]");
        createdAtOAuthClient = findProperty("createdAt[OAuthClient]");
        oauthClientByClientId = findProperty("oauthClient[STRING[80]]");

        tokenOAuthRefreshToken = findProperty("token[OAuthRefreshToken]");
        clientOAuthRefreshToken = findProperty("client[OAuthRefreshToken]");
        userOAuthRefreshToken = findProperty("user[OAuthRefreshToken]");
        expiresAtOAuthRefreshToken = findProperty("expiresAt[OAuthRefreshToken]");
        revokedAtOAuthRefreshToken = findProperty("revokedAt[OAuthRefreshToken]");
        oauthRefreshTokenByToken = findProperty("oauthRefreshToken[STRING[100]]");

        oauthAccessTokenExpiration = findProperty("oauthAccessTokenExpiration[]");
        oauthRefreshTokenExpiration = findProperty("oauthRefreshTokenExpiration[]");
        oauthAuthCodeExpiration = findProperty("oauthAuthCodeExpiration[]");

        oauth2id = findProperty("id[OAuth2]");
        oauth2ClientId = findProperty("clientId[OAuth2]");
        oauth2ClientSecret = findProperty("clientSecret[OAuth2]");
        oauth2ClientAuthenticationMethod = findProperty("clientAuthenticationMethod[OAuth2]");
        oauth2Scope = findProperty("scope[OAuth2]");
        oauth2AuthorizationUri = findProperty("authorizationUri[OAuth2]");
        oauth2TokenUri = findProperty("tokenUri[OAuth2]");
        oauth2JwkSetUri = findProperty("jwkSetUri[OAuth2]");
        oauth2UserInfoUri = findProperty("userInfoUri[OAuth2]");
        oauth2UserNameAttributeName = findProperty("userNameAttributeName[OAuth2]");
        oauth2ClientName = findProperty("clientName[OAuth2]");

        use2FA = findProperty("use2FA[]");
        twoFaExpiry = findProperty("twoFaExpiry[]");
        login2FA = findProperty("login2FA[]");

        language = findProperty("language[CustomUser]");
        country = findProperty("country[CustomUser]");
        timeZone = findProperty("timeZone[CustomUser]");
        twoDigitYearStart = findProperty("twoDigitYearStart[CustomUser]");
        dateFormat = findProperty("dateFormat[CustomUser]");
        timeFormat = findProperty("timeFormat[CustomUser]");

        clientCountry = findProperty("clientCountry[CustomUser]");
        clientLanguage = findProperty("clientLanguage[CustomUser]");
        clientTimeZone = findProperty("clientTimeZone[CustomUser]");
        clientDateFormat = findProperty("clientDateFormat[CustomUser]");
        clientTimeFormat = findProperty("clientTimeFormat[CustomUser]");

        defaultLanguage = findProperty("defaultUserLanguage[]");
        defaultCountry = findProperty("defaultUserCountry[]");
        defaultTimezone = findProperty("defaultUserTimezone[]");
        defaultTwoDigitYearStart = findProperty("defaultUserTwoDigitYearStart[]");
        defaultDateFormat = findProperty("defaultUserDateFormat[]");
        defaultTimeFormat = findProperty("defaultUserTimeFormat[]");

        serverLanguage = findProperty("serverLanguage[]");
        serverCountry = findProperty("serverCountry[]");
        serverTimezone = findProperty("serverTimezone[]");
        serverTwoDigitYearStart = findProperty("serverTwoDigitYearStart[]");
        serverDateFormat = findProperty("serverDateFormat[]");
        serverTimeFormat = findProperty("serverTimeFormat[]");

        userFontSize = findProperty("fontSize[CustomUser]");

        storeNavigatorSettingsForComputer = findProperty("storeNavigatorSettingsForComputer[]");
        clientColorTheme = findProperty("clientColorTheme[DesignEnv]");

        deliveredNotificationAction = findAction("deliveredNotificationAction[CustomUser]");
        
        syncUsers = findAction("syncUsers[ISTRING[100], JSONFILE]");
    }

    public boolean checkPassword(DataSession session, DataObject userObject, String password) throws SQLException, SQLHandledException {
        String universalPassword = Settings.get().getUniversalPassword();
        if (!isEmpty(universalPassword) && universalPassword.equals(password)) {
            return true;
        }
        String hashPassword = (String) sha256PasswordCustomUser.read(session, userObject);
        String newHashInput = BaseUtils.calculateBase64Hash("SHA-256", nullTrim(password), UserInfo.salt);
        return hashPassword != null && hashPassword.trim().equals(newHashInput);
    }
}