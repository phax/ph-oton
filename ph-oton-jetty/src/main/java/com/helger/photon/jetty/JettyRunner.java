/*
 * Copyright (C) 2014-2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.photon.jetty;

import java.io.IOException;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.jetty.server.Server;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.GuardedBy;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.base.concurrent.SimpleLock;
import com.helger.base.exception.InitializationException;

/**
 * A simple wrapper around Jetty. It synchronously starts and stops Jetty.
 *
 * @author Philip Helger
 * @since 7.0.2
 */
@ThreadSafe
public class JettyRunner extends JettyStarter
{
  private static final Logger LOGGER = LoggerFactory.getLogger (JettyRunner.class);

  private final SimpleLock m_aLock = new SimpleLock ();
  @GuardedBy ("m_aLock")
  private Thread m_aThread;
  private final Semaphore m_aServerStartedSem = new Semaphore (0);
  private final AtomicBoolean m_aServerStartupSuccess = new AtomicBoolean (true);
  private volatile Server m_aServer;

  public JettyRunner ()
  {
    this ("JettyRunner");
  }

  public JettyRunner (@NonNull @Nonempty final String sAppName)
  {
    super (sAppName);
  }

  @Override
  protected void onServerStarted (@NonNull final Server aServer)
  {
    // Remember the server, so that it can be stopped without the stop monitor
    m_aServer = aServer;
    // Notify that server started
    m_aServerStartedSem.release ();
  }

  @Override
  protected void onServerStartFailure (@NonNull final Server aServer, @NonNull final Throwable t)
  {
    // Server start failed - remember that
    m_aServerStartupSuccess.set (false);
    m_aServerStartedSem.release ();
  }

  public void startServer () throws Exception
  {
    m_aLock.lock ();
    try
    {
      if (m_aThread != null)
        throw new IllegalStateException ("Jetty is already running!");

      m_aServerStartupSuccess.set (true);
      // Remove any left-over permit from a previous run
      m_aServerStartedSem.drainPermits ();
      m_aServer = null;
      m_aThread = new Thread (() -> {
        try
        {
          run ();
        }
        catch (final Throwable t)
        {
          LOGGER.error ("Error running Jetty", t);
          // Make sure startServer does not wait forever, if the error occurred before the startup
          // callbacks were invoked
          m_aServerStartupSuccess.set (false);
          m_aServerStartedSem.release ();
        }
      }, "JettyRunner");
      m_aThread.setDaemon (true);
      m_aThread.start ();

      // Wait until server started
      m_aServerStartedSem.acquire ();

      if (!m_aServerStartupSuccess.get ())
        throw new InitializationException ("Failed to start Jetty:" +
                                           getPort () +
                                           ":" +
                                           getStopPort () +
                                           " - see logs for details");
    }
    finally
    {
      m_aLock.unlock ();
    }
  }

  public void shutDownServer () throws IOException, InterruptedException
  {
    m_aLock.lock ();
    try
    {
      if (m_aThread != null)
      {
        if (isRunStopMonitor ())
          new JettyStopper ().setStopPort (getStopPort ()).setStopKey (getStopKey ()).run ();
        else
        {
          // No stop monitor is running - stop the server directly
          final Server aServer = m_aServer;
          if (aServer != null)
            try
            {
              aServer.stop ();
            }
            catch (final Exception ex)
            {
              throw new IOException ("Failed to stop Jetty", ex);
            }
        }
        m_aThread.join ();
        m_aThread = null;
        m_aServer = null;
      }
    }
    finally
    {
      m_aLock.unlock ();
    }
  }
}
