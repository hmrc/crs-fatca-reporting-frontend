/*
 * Copyright 2025 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package controllers.elections.crs

import base.SpecBase
import controllers.routes
import forms.ElectCrsGrossProceedsFormProvider
import models.{CRS, CRSReportType, MessageSpecData, NormalMode, UserAnswers, ValidatedFileData}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.when
import org.scalatestplus.mockito.MockitoSugar
import pages.ValidXMLPage
import pages.elections.crs.ElectCrsGrossProceedsPage
import play.api.data.Form
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import repositories.SessionRepository
import views.html.elections.crs.ElectCrsGrossProceedsView

import scala.concurrent.Future

class ElectCrsGrossProceedsControllerSpec extends SpecBase with MockitoSugar {

  val formProvider        = new ElectCrsGrossProceedsFormProvider()
  val form: Form[Boolean] = formProvider()

  lazy val electCrsGrossProceedsRoute: String = controllers.elections.crs.routes.ElectCrsGrossProceedsController.onPageLoad(NormalMode).url
  lazy val pageUnavailableUrl: String         = controllers.routes.PageUnavailableController.onPageLoad().url

  val crsMessageSpec: MessageSpecData = getMessageSpecData(CRS, CRSReportType.TestData)

  val xmlData                     = getValidatedFileData(crsMessageSpec)
  val crsUserAnswers: UserAnswers = UserAnswers(userAnswersId).set(ValidXMLPage, xmlData).success.value

  "ElectCrsGrossProceeds Controller" - {

    "must return OK and the correct view for a GET" in {

      val application = applicationBuilder(userAnswers = Some(crsUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, electCrsGrossProceedsRoute)

        val result = route(application, request).value

        val view = application.injector.instanceOf[ElectCrsGrossProceedsView]

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(fiForAction.FIName, form, NormalMode)(request, messages(application)).toString
      }
    }

    "must return to page unavailable when xml valid page is not present in user answers GET" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, electCrsGrossProceedsRoute)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual pageUnavailableUrl
      }
    }

    "must populate the view correctly on a GET when the question has previously been answered" in {

      val userAnswers = crsUserAnswers.set(ElectCrsGrossProceedsPage, true).success.value

      val application = applicationBuilder(userAnswers = Some(userAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, electCrsGrossProceedsRoute)

        val view = application.injector.instanceOf[ElectCrsGrossProceedsView]

        val result = route(application, request).value

        status(result) mustEqual OK
        contentAsString(result) mustEqual view(fiForAction.FIName, form.fill(true), NormalMode)(request, messages(application)).toString
      }
    }

    "must redirect to the next page when valid data is submitted" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(crsUserAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, electCrsGrossProceedsRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual routes.CheckYourFileDetailsController.onPageLoad().url
      }
    }

    "must redirect to page unavailable when xml valid page is missing from user answers on submit" in {

      val mockSessionRepository = mock[SessionRepository]

      when(mockSessionRepository.set(any())) thenReturn Future.successful(true)

      val application =
        applicationBuilder(userAnswers = Some(emptyUserAnswers))
          .overrides(
            bind[SessionRepository].toInstance(mockSessionRepository)
          )
          .build()

      running(application) {
        val request =
          FakeRequest(POST, electCrsGrossProceedsRoute)
            .withFormUrlEncodedBody(("value", "true"))

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual pageUnavailableUrl
      }
    }

    "must return a Bad Request and errors when invalid data is submitted" in {

      val application = applicationBuilder(userAnswers = Some(crsUserAnswers)).build()

      running(application) {
        val request =
          FakeRequest(POST, electCrsGrossProceedsRoute)
            .withFormUrlEncodedBody(("value", ""))

        val boundForm = form.bind(Map("value" -> ""))

        val view = application.injector.instanceOf[ElectCrsGrossProceedsView]

        val result = route(application, request).value

        status(result) mustEqual BAD_REQUEST
        contentAsString(result) mustEqual view(fiForAction.FIName, boundForm, NormalMode)(request, messages(application)).toString
      }
    }
  }
}
