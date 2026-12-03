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

package controllers

import base.SpecBase
import models.CRSReportType.NewInformation
import models.fileDetails.FileDetails
import models.financialInstitutions.*
import models.submission.*
import models.submission.fileDetails.Accepted
import models.{submission, CRS, CRSReportType, UserAnswers}
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito
import org.mockito.Mockito.*
import pages.{GiinAndElectionStatusPage, ValidXMLPage}
import play.api.inject
import play.api.inject.bind
import play.api.test.FakeRequest
import play.api.test.Helpers.*
import services.{FiService, FileDetailsService, SubscriptionService}
import uk.gov.hmrc.http.HeaderCarrier

import java.time.{LocalDate, LocalDateTime}
import scala.concurrent.{ExecutionContext, Future}

class FileConfirmationControllerSpec extends SpecBase {

  val messageSpecData = getMessageSpecData(CRS, fiNameFromFim = "Some-fi-name", reportType = NewInformation)

  val ua: UserAnswers = emptyUserAnswers
    .withPage(ValidXMLPage, getValidatedFileData(messageSpecData))
    .withPage(GiinAndElectionStatusPage, GiinAndElectionDBStatus(giinStatus = true, electionStatus = false))
  val mockFileDetailsService: FileDetailsService = mock[FileDetailsService]
  val mockSubscription: SubscriptionService      = mock[SubscriptionService]
  val mockFiService: FiService                   = mock[FiService]
  val submittedTime                              = LocalDateTime.parse("2025-09-12T12:01:00")
  val reportingDate                              = LocalDate.of(2026, 1, 1)
  val conversationId                             = ConversationId("conversation-123")

  "FileConfirmation Controller" - {
    val fileDetails = FileDetails(
      _id = conversationId,
      enrolmentId = "XACBC0000123456",
      messageRefId = "c-8-new-f-va",
      reportingEntityName = Some("Some-fi-name"),
      status = Accepted,
      name = "name.xml",
      submitted = submittedTime,
      lastUpdated = submittedTime,
      reportingPeriod = reportingDate,
      messageType = CRS,
      reportType = CRSReportType.NewInformation,
      isManual = true,
      electionSubmitted = Some(false),
      sendingCompanyIn = "123456"
    )

    val fi = FIDetail(
      "123456",
      "Some fi name",
      "subscriptionId",
      List(TINDetails(TINType = TINType.UTR, TIN = "1234567890", IssuedBy = "GB")),
      Some("689344444"),
      IsFIUser = false,
      AddressDetails = AddressDetails(
        AddressLine1 = "22",
        AddressLine2 = Some("Test Street"),
        AddressLine3 = Some("Test Town"),
        AddressLine4 = Some("Test Town"),
        CountryCode = Some("GB"),
        PostalCode = Some("TEST BBB")
      ),
      PrimaryContactDetails = Some(ContactDetails(ContactName = "Test User Three", EmailAddress = "test@email.com", PhoneNumber = Some("0223458888"))),
      SecondaryContactDetails =
        Some(ContactDetails(ContactName = "Test User Four", EmailAddress = "testuserfour@example.com", PhoneNumber = Some("0123456789")))
    )

    "must return OK and the correct view for a GET" in {

      when(mockFileDetailsService.getFileDetails(any[ConversationId])(any[HeaderCarrier](), any[ExecutionContext]()))
        .thenReturn(Future.successful(Some(fileDetails)))
      when(mockSubscription.getSubscription(any())(using any[HeaderCarrier])).thenReturn(Future.successful(subscriptionResponse))
      when(mockFiService.getFi(any(), any())(using any[HeaderCarrier])).thenReturn(Future.successful(fi))
      val application = applicationBuilder(userAnswers = Some(ua))
        .overrides(
          bind[FileDetailsService].toInstance(mockFileDetailsService),
          bind[FiService].toInstance(mockFiService),
          bind[SubscriptionService].toInstance(mockSubscription)
        )
        .build()

      running(application) {
        val request = FakeRequest(GET, routes.FileConfirmationController.onPageLoad(conversationId.value).url)

        val result = route(application, request).value

        status(result) mustEqual OK
        val resultHtml = contentAsString(result)
        resultHtml must include("c-8-new-f-va")
        resultHtml must include("CRS")
        resultHtml must include("Some-fi-name")
        resultHtml must include("New information")
        resultHtml must include("12 September 2025")
        resultHtml must include("12:01pm")
        resultHtml must include("test@email.com")
        resultHtml must include("make any elections for Some fi name in the service")
        resultHtml must include(
          "http://localhost:10039/crs-fatca-manual-submission-frontend/elections/manage-elections-for-2026?fiId=123456"
        )
      }
    }

    "must redirect to page unavailable when invalid conversation id is used" in {

      val application = applicationBuilder(userAnswers = Some(emptyUserAnswers)).build()

      running(application) {
        val request = FakeRequest(GET, routes.FileConfirmationController.onPageLoad(conversationId.value).url)

        val result = route(application, request).value

        status(result) mustEqual SEE_OTHER
        redirectLocation(result).value mustEqual controllers.routes.PageUnavailableController.onPageLoad().url
      }
    }
  }
}
