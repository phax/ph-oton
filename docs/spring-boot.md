# Running ph-oton on Spring Boot (embedded Tomcat)

This guide shows how to run a web application based on `ph-oton-bootstrap5-stub` with the embedded Tomcat of Spring Boot.
The example was tested with Spring Boot 4.2.0, ph-oton 10.9.0 and ph-oton-bootstrap5 1.0.4.

## What is different compared to a WAR

| Topic | WAR in a servlet container | Spring Boot |
|-------|----------------------------|-------------|
| ph-oton servlets and filter | Registered by `PhotonStubServletContainerInitializer` | Call `PhotonStubServletInitializer.registerServlets` yourself |
| Application listener and servlets | `web.xml` | `ServletContextInitializer` bean |
| Logging | log4j artefacts of the stub | Logback of Spring Boot, so exclude log4j |
| Configuration | `context-param` in `web.xml` or your own overrides | Your own overrides in the application listener |

Embedded Tomcat does not run the `ServletContainerInitializer` that the stub declares in `META-INF/services/jakarta.servlet.ServletContainerInitializer`.
Without the explicit call, the ph-oton servlets are missing and e.g. all CSS and JS files below `/stream/` return `404`.

## Maven

`spring-boot-starter-web` is required, as it provides the embedded Tomcat and the Servlet API.

```xml
<parent>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-parent</artifactId>
  <version>4.2.0</version>
</parent>

<properties>
  <ph-oton.version>10.9.0</ph-oton.version>
  <ph-oton-bootstrap5.version>1.0.4</ph-oton-bootstrap5.version>
</properties>

<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>com.helger.photon</groupId>
      <artifactId>ph-oton-bom</artifactId>
      <version>${ph-oton.version}</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
    <dependency>
      <groupId>com.helger.photon</groupId>
      <artifactId>ph-oton-bootstrap5-bom</artifactId>
      <version>${ph-oton-bootstrap5.version}</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>

<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
  </dependency>
  <dependency>
    <groupId>com.helger.photon</groupId>
    <artifactId>ph-oton-bootstrap5-stub</artifactId>
    <exclusions>
      <!-- Spring Boot uses Logback -->
      <exclusion>
        <groupId>org.apache.logging.log4j</groupId>
        <artifactId>log4j-core</artifactId>
      </exclusion>
      <exclusion>
        <groupId>org.apache.logging.log4j</groupId>
        <artifactId>log4j-slf4j2-impl</artifactId>
      </exclusion>
      <exclusion>
        <groupId>org.apache.logging.log4j</groupId>
        <artifactId>log4j-web</artifactId>
      </exclusion>
    </exclusions>
  </dependency>
</dependencies>

<build>
  <plugins>
    <plugin>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-maven-plugin</artifactId>
    </plugin>
  </plugins>
</build>
```

Without the exclusions, SLF4J reports multiple providers on startup.
Keep `jul-to-slf4j`, which the stub uses to redirect `java.util.logging`.

## Minimal example

All classes are in the package `com.example.demo`.

### `DemoApplication.java`

```java
package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DemoApplication
{
  public static void main (final String [] args)
  {
    SpringApplication.run (DemoApplication.class, args);
  }
}
```

### `PhotonConfiguration.java`

This replaces the `web.xml` and the `ServletContainerInitializer` of the stub.

```java
package com.example.demo;

import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.helger.photon.bootstrap5.stub.init.PhotonStubServletInitializer;
import com.helger.photon.core.servlet.AbstractPublicApplicationServlet;

import jakarta.servlet.Servlet;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletRegistration;

@Configuration (proxyBeanMethods = false)
public class PhotonConfiguration
{
  @Bean
  public ServletContextInitializer photonInitializer ()
  {
    return aSC -> {
      // 1. The application listener must be first: it creates the global scope
      aSC.addListener (new AppWebAppListener ());

      // 2. Replaces the ServletContainerInitializer of the stub
      PhotonStubServletInitializer.registerServlets (aSC);

      // 3. The application servlets: registered by class, not as instances
      _addServlet (aSC,
                   "PublicApplicationServlet",
                   PublicApplicationServlet.class,
                   AbstractPublicApplicationServlet.SERVLET_DEFAULT_PATH + "/*");
      // The empty pattern matches the context root only
      _addServlet (aSC, "AppRootServlet", AppRootServlet.class, "");
    };
  }

  private static void _addServlet (final ServletContext aSC,
                                   final String sName,
                                   final Class <? extends Servlet> aClass,
                                   final String sUrlPattern)
  {
    final ServletRegistration.Dynamic aReg = aSC.addServlet (sName, aClass);
    aReg.setAsyncSupported (true);
    aReg.addMapping (sUrlPattern);
  }
}
```

Two rules apply here:

* **The application listener comes first.**
  `registerServlets` also adds the listener of the stub, which needs the global scope that your `WebAppListener` creates.
  In the wrong order the startup fails with `IllegalStateException: No global web scope object has been set!`.
  Registering both in the same initializer, as above, makes the order explicit.
  If you use a separate `ServletListenerRegistrationBean` and `ServletContextInitializer` instead, note that `@Order` on the two `@Bean` methods does not change their relative order.
* **Do not create servlet instances yourself.**
  Application servlets like `PublicApplicationServlet` need the global scope in their constructor.
  A `ServletRegistrationBean` with `new PublicApplicationServlet ()` is created before the listener ran and fails with `No global scope object has been set!`.
  Servlets registered by class are created by the container on first use.

### `AppWebAppListener.java`

```java
package com.example.demo;

import java.util.Locale;

import com.helger.config.ConfigFactory;
import com.helger.photon.bootstrap5.servlet.WebAppListenerBootstrap;
import com.helger.photon.core.appid.CApplicationID;
import com.helger.photon.core.appid.PhotonGlobalState;
import com.helger.photon.core.locale.ILocaleManager;
import com.helger.photon.core.menu.MenuTree;
import com.helger.servlet.response.UnifiedResponseDefaultSettings;

import jakarta.servlet.ServletContext;

public class AppWebAppListener extends WebAppListenerBootstrap
{
  @Override
  protected String getInitParameterDebug (final ServletContext aSC)
  {
    return ConfigFactory.getDefaultConfig ().getAsString ("global.debug");
  }

  @Override
  protected String getInitParameterProduction (final ServletContext aSC)
  {
    return ConfigFactory.getDefaultConfig ().getAsString ("global.production");
  }

  @Override
  protected String getDataPath (final ServletContext aSC)
  {
    return ConfigFactory.getDefaultConfig ().getAsString ("global.datapath");
  }

  @Override
  protected boolean shouldCheckFileAccess (final ServletContext aSC)
  {
    return false;
  }

  @Override
  protected void initGlobalSettings ()
  {
    // See "Default response headers"
    UnifiedResponseDefaultSettings.removeStrictTransportSecurity ();
  }

  @Override
  protected void initLocales (final ILocaleManager aLocaleMgr)
  {
    aLocaleMgr.registerLocale (Locale.US);
    aLocaleMgr.setDefaultLocale (Locale.US);
  }

  @Override
  protected void initMenu ()
  {
    final MenuTree aMenuTree = new MenuTree ();
    aMenuTree.createRootItem (new PageStart ("start"));
    aMenuTree.setDefaultMenuItemID ("start");
    PhotonGlobalState.state (CApplicationID.APP_ID_PUBLIC).setMenuTree (aMenuTree);
  }
}
```

### `PageStart.java`

```java
package com.example.demo;

import com.helger.html.hc.html.grouping.HCP;
import com.helger.photon.uicore.page.AbstractWebPage;
import com.helger.photon.uicore.page.WebPageExecutionContext;

public class PageStart extends AbstractWebPage <WebPageExecutionContext>
{
  public PageStart (final String sID)
  {
    super (sID, getAsMLT ("Start"), null);
  }

  @Override
  protected void fillContent (final WebPageExecutionContext aWPEC)
  {
    aWPEC.getNodeList ().addChild (new HCP ().addChild ("Hello from ph-oton on Spring Boot"));
  }
}
```

### `PublicApplicationServlet.java`

```java
package com.example.demo;

import com.helger.html.hc.html.root.HCHtml;
import com.helger.photon.app.html.IHTMLProvider;
import com.helger.photon.bootstrap5.uictrls.ext.BootstrapPageRenderer;
import com.helger.photon.core.appid.RequestSettings;
import com.helger.photon.core.execcontext.ISimpleWebExecutionContext;
import com.helger.photon.core.execcontext.LayoutExecutionContext;
import com.helger.photon.core.html.AbstractSWECHTMLProvider;
import com.helger.photon.core.servlet.AbstractApplicationXServletHandler;
import com.helger.photon.core.servlet.AbstractPublicApplicationServlet;
import com.helger.web.scope.IRequestWebScopeWithoutResponse;

public class PublicApplicationServlet extends AbstractPublicApplicationServlet
{
  public PublicApplicationServlet ()
  {
    super (new AbstractApplicationXServletHandler ()
    {
      @Override
      protected IHTMLProvider createHTMLProvider (final IRequestWebScopeWithoutResponse aRequestScope)
      {
        return new AbstractSWECHTMLProvider ()
        {
          @Override
          protected void fillBody (final ISimpleWebExecutionContext aSWEC, final HCHtml aHtml)
          {
            final LayoutExecutionContext aLEC = new LayoutExecutionContext (aSWEC,
                                                                            RequestSettings.getMenuItem (aSWEC.getRequestScope ()));
            aHtml.head ().setPageTitle ("Demo");
            aHtml.body ().addChild (BootstrapPageRenderer.getPageContent (aLEC));
          }
        };
      }
    });
  }
}
```

### `AppRootServlet.java`

Redirects the context root to the public application.

```java
package com.example.demo;

import com.helger.http.EHttpMethod;
import com.helger.photon.core.servlet.AbstractPublicApplicationServlet;
import com.helger.photon.core.servlet.RootXServletHandler;
import com.helger.xservlet.AbstractXServlet;

public class AppRootServlet extends AbstractXServlet
{
  public AppRootServlet ()
  {
    handlerRegistry ().registerHandler (EHttpMethod.GET,
                                        new RootXServletHandler (AbstractPublicApplicationServlet.SERVLET_DEFAULT_PATH));
    handlerRegistry ().copyHandlerToAll (EHttpMethod.GET);
  }
}
```

### `src/main/resources/application.properties`

```properties
global.debug=false
global.production=false
global.datapath=generated/
```

Build with `mvn package`, start with `java -jar target/<artifact>-<version>.jar` and open http://localhost:8080/.

## Global configuration keys

ph-oton itself does not read any `global.*` key.
They are a convention of the applications: your `WebAppListener` reads them and returns the values from the overridden methods.

| Key in the example | Overridden method | Default without override (servlet context init parameter) | Meaning |
|--------------------|-------------------|-----------------------------------------------------------|---------|
| `global.debug` | `getInitParameterDebug` | `debug` | Debug mode |
| `global.production` | `getInitParameterProduction` | `production` | Production mode |
| `global.datapath` | `getDataPath` | `dataPath` | Directory for the application data (users, roles etc.). A relative path is resolved against the working directory. Without a value the servlet context path is used, which is not a persistent location with embedded Tomcat. |

The example reads the values with [ph-config](https://github.com/phax/ph-commons) (`ConfigFactory.getDefaultConfig ()`) and **not** with the Spring `Environment`.
The most relevant sources, highest priority first, are:

1. Java system properties, e.g. `-Dglobal.datapath=/var/data`
2. Environment variables, e.g. `GLOBAL_DATAPATH=/var/data`
3. `private-application.properties`
4. `application.properties`

Spring specific sources like `application.yml`, Spring profiles or command line arguments like `--global.datapath=...` are not visible to ph-config.
If you need them, pass the Spring `Environment` into your listener and read the values from there.

## Default response headers

Responses created by ph-oton servlets contain these headers by default:

| Header | Default value |
|--------|---------------|
| `Strict-Transport-Security` | `max-age=63072000;includeSubDomains` |
| `X-Content-Type-Options` | `nosniff` |
| `X-Frame-Options` | `SAMEORIGIN` |
| `Referrer-Policy` | `strict-origin-when-cross-origin` |

`Strict-Transport-Security` is also sent for plain HTTP requests (see [ph-web#8](https://github.com/phax/ph-web/issues/8)).
The defaults are changed with `UnifiedResponseDefaultSettings` of ph-web, e.g. in `initGlobalSettings`:

```java
UnifiedResponseDefaultSettings.removeStrictTransportSecurity ();
UnifiedResponseDefaultSettings.setXFrameOptions (EXFrameOptionType.DENY, null);
UnifiedResponseDefaultSettings.setReferrerPolicy (EHttpReferrerPolicy.SAME_ORIGIN);
UnifiedResponseDefaultSettings.setResponseHeader ("X-My-Header", "value");
```

These settings only affect responses created by ph-oton.
Responses of Spring itself, like the `404` for an unknown path, do not contain them.
To cover all responses, or to send `Strict-Transport-Security` for HTTPS requests only, register a servlet filter via a `FilterRegistrationBean`.
Behind a TLS terminating proxy `HttpServletRequest.isSecure ()` is only `true` if the forwarded headers are evaluated, e.g. with `server.forward-headers-strategy=native`.

## Limitations

`PhotonStubServletInitializer.registerServlets` registers the servlets only once per class loader.
A second servlet context in the same JVM, e.g. a second Spring application context in tests, does not get the ph-oton servlets.
