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

import cats.data.OptionT
import cats.data.OptionT.*
import controllers.actions.*
import models.fileDetails.{FiId, FileDetailsModel}
import models.submission.ConversationId
import models.subscription.SubscriptionId
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.{FiService, FileDetailsService, SubscriptionService}
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import utils.DateTimeFormats.dateFormatterForFileConfirmation
import utils.{createManageElectionsPath, DateTimeFormats}
import viewmodels.FileConfirmationViewModel
import views.html.FileConfirmationView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class FileConfirmationController @Inject() (
  override val messagesApi: MessagesApi,
  identify: IdentifierAction,
  subscriptionService: SubscriptionService,
  fiService: FiService,
  fileDetailsService: FileDetailsService,
  val controllerComponents: MessagesControllerComponents,
  view: FileConfirmationView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  def onPageLoad(conversationId: String): Action[AnyContent] = identify.async {
    implicit request =>
      val subscriptionId = SubscriptionId(request.fatcaId)
      (for {
        maybeFile           <- liftF(fileDetailsService.getFileDetails(ConversationId(conversationId)))
        fileDetailFromMongo <- fromOption[Future](maybeFile)
        subscription        <- liftF(subscriptionService.getSubscription(subscriptionId))
        fiDetail            <- liftF(fiService.getFi(subscriptionId, FiId(fileDetailFromMongo.sendingCompanyIn)))
      } yield
        val fileDetailsModel = FileDetailsModel(fileDetailFromMongo, fiDetail.FIName)
        val date             = fileDetailsModel.submitted.format(dateFormatterForFileConfirmation())
        val time             = DateTimeFormats.formatTimeForFileConfirmation(fileDetailsModel.submitted)

        val fileSummary                = FileConfirmationViewModel.getSummaryRows(fileDetailsModel)
        val primaryContactEmail        = subscription.success.crfaSubscriptionDetails.primaryContact.email
        val mayBeSecondaryContactEmail = subscription.success.crfaSubscriptionDetails.secondaryContact.map(_.email)
        val paraContent =
          if (fiDetail.IsFIUser) {
            FileConfirmationViewModel.getEmailParagraphForFI(primaryContactEmail, mayBeSecondaryContactEmail)
          } else {
            val maybeFIPrimaryContactEmail   = fiDetail.PrimaryContactDetails.map(_.EmailAddress)
            val maybeFISecondaryContactEmail = fiDetail.SecondaryContactDetails.map(_.EmailAddress)
            FileConfirmationViewModel.getEmailParagraphForNonFI(
              primaryContactEmail,
              mayBeSecondaryContactEmail,
              maybeFIPrimaryContactEmail,
              maybeFISecondaryContactEmail
            )
          }
        val hasElectionFailed: Boolean = fileDetailFromMongo.electionSubmitted.contains(false)
        Ok(view(fileSummary, paraContent, date, time, hasElectionFailed, fiDetail.FIName, createManageElectionsPath(fileDetailFromMongo)))
      ).getOrElse(
        Redirect(controllers.routes.PageUnavailableController.onPageLoad().url)
      )
  }
}
