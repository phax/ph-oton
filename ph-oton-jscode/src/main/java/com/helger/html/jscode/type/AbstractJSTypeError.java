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
package com.helger.html.jscode.type;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.Immutable;
import com.helger.html.jscode.JSExpr;
import com.helger.html.jscode.JSInvocation;

/**
 * Base class for the JS built-in '*Error' types
 *
 * @author Philip Helger
 */
@Immutable
public abstract class AbstractJSTypeError extends JSPrimitiveType
{
  public AbstractJSTypeError (@NonNull @Nonempty final String sName)
  {
    super (sName);
  }

  @NonNull
  public JSInvocation _new (@NonNull final String sMsg)
  {
    return _new (JSExpr.lit (sMsg));
  }

  @NonNull
  public JSInvocation _new (@NonNull final String sMsg, @NonNull final String sFilename)
  {
    return _new (JSExpr.lit (sMsg), JSExpr.lit (sFilename));
  }

  @NonNull
  public JSInvocation _new (@NonNull final String sMsg, @NonNull final String sFilename, final int nLineNumber)
  {
    return _new (JSExpr.lit (sMsg), JSExpr.lit (sFilename), JSExpr.lit (nLineNumber));
  }
}
