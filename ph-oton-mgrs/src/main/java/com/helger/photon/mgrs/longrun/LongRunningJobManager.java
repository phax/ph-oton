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
package com.helger.photon.mgrs.longrun;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.annotation.Nonnegative;
import com.helger.annotation.concurrent.GuardedBy;
import com.helger.annotation.concurrent.ThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.base.CGlobal;
import com.helger.base.concurrent.SimpleReadWriteLock;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.id.factory.GlobalIDFactory;
import com.helger.base.state.ESuccess;
import com.helger.collection.commons.CommonsHashMap;
import com.helger.collection.commons.ICommonsCollection;
import com.helger.collection.commons.ICommonsMap;

@ThreadSafe
public final class LongRunningJobManager
{
  private static final Logger LOGGER = LoggerFactory.getLogger (LongRunningJobManager.class);

  private final SimpleReadWriteLock m_aRWLock = new SimpleReadWriteLock ();
  @GuardedBy ("m_aRWLock")
  private final ICommonsMap <String, LongRunningJobData> m_aRunningJobs = new CommonsHashMap <> ();
  private final ILongRunningJobResultManager m_aResultMgr;

  public LongRunningJobManager (@NonNull final ILongRunningJobResultManager aResultMgr)
  {
    m_aResultMgr = ValueEnforcer.notNull (aResultMgr, "ResultMgr");
  }

  /**
   * Start a long running job
   *
   * @param aJob
   *        The job that is to be started
   * @param sStartingUserID
   *        The ID of the user who started the job
   * @return The internal long running job ID
   */
  @NonNull
  @Nonempty
  public String onStartJob (@NonNull final ILongRunningJob aJob, @Nullable final String sStartingUserID)
  {
    ValueEnforcer.notNull (aJob, "Job");

    // Create a new unique ID
    final String sJobID = GlobalIDFactory.getNewPersistentStringID ();
    final LongRunningJobData aJobData = new LongRunningJobData (sJobID,
                                                                aJob.getJobType (),
                                                                aJob.getJobDescription (),
                                                                sStartingUserID);

    // Start the telemetry span before the job data is published to other threads
    LongRunningJobTelemetry.onJobStart (aJobData);

    m_aRWLock.writeLocked (() -> m_aRunningJobs.put (sJobID, aJobData));
    return sJobID;
  }

  /**
   * End a job.
   *
   * @param sJobID
   *        The internal long running job ID created from
   *        {@link #onStartJob(ILongRunningJob,String)}.
   * @param eExecSuccess
   *        Was the job execution successful or not from a technical point of view? May not be
   *        <code>null</code>. If a JobExecutionException was thrown, this should be
   *        {@link ESuccess#FAILURE}.
   * @param aResult
   *        The main job results.
   */
  public void onEndJob (@Nullable final String sJobID,
                        @NonNull final ESuccess eExecSuccess,
                        @NonNull final LongRunningJobResult aResult)
  {
    ValueEnforcer.notNull (eExecSuccess, "ExecSuccess");
    ValueEnforcer.notNull (aResult, "Result");

    // Remove from running job list
    final LongRunningJobData aJobData = m_aRWLock.writeLockedGet (() -> {
      final LongRunningJobData ret = m_aRunningJobs.remove (sJobID);
      if (ret == null)
        throw new IllegalArgumentException ("Illegal job ID '" + sJobID + "' passed!");

      // End the job - inside the writeLock
      ret.onJobEnd (eExecSuccess, aResult);
      return ret;
    });

    try
    {
      // Remember it
      m_aResultMgr.addResult (aJobData);
    }
    finally
    {
      // Emit the metrics and close the telemetry span opened in onStartJob
      LongRunningJobTelemetry.onJobEnd (aJobData, eExecSuccess, aResult);
    }
  }

  @Nonnegative
  public int getRunningJobCount ()
  {
    return m_aRWLock.readLockedInt (m_aRunningJobs::size);
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsCollection <LongRunningJobData> getAllRunningJobs ()
  {
    return m_aRWLock.readLockedGet (m_aRunningJobs::copyOfValues);
  }

  public void waitUntilAllJobsAreFinished () throws InterruptedException
  {
    // Wait until all long running jobs are finished
    int nWaitSeconds = 1;
    while (true)
    {
      final int nRunningJobCount = getRunningJobCount ();
      if (nRunningJobCount == 0)
        break;

      LOGGER.error ("There are still " +
                    nRunningJobCount +
                    " long running jobs in the background! Waiting for them to finish...");

      // Wait some time
      Thread.sleep (nWaitSeconds * CGlobal.MILLISECONDS_PER_SECOND);

      if (nWaitSeconds < 10)
        nWaitSeconds++;
    }
  }
}
