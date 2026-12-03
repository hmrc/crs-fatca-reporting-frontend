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

import controllers.actions.*
import forms.ElectCrsGrossProceedsFormProvider
import models.Mode
import navigation.Navigator
import pages.elections.crs.ElectCrsGrossProceedsPage
import play.api.i18n.{I18nSupport, MessagesApi}
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import repositories.SessionRepository
import uk.gov.hmrc.play.bootstrap.frontend.controller.FrontendBaseController
import views.html.elections.crs.ElectCrsGrossProceedsView

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class ElectCrsGrossProceedsController @Inject() (
  override val messagesApi: MessagesApi,
  sessionRepository: SessionRepository,
  navigator: Navigator,
  identify: IdentifierAction,
  getData: DataRetrievalAction,
  xmlWithFI: ValidXmlWithFiDetailAction,
  requireData: DataRequiredAction,
  formProvider: ElectCrsGrossProceedsFormProvider,
  val controllerComponents: MessagesControllerComponents,
  view: ElectCrsGrossProceedsView
)(implicit ec: ExecutionContext)
    extends FrontendBaseController
    with I18nSupport {

  val form = formProvider()

  def onPageLoad(mode: Mode): Action[AnyContent] = (identify andThen getData andThen requireData andThen xmlWithFI) {
    implicit request =>
      val messageSpecData = request.validXml.messageSpecData

      val preparedForm = request.userAnswers.get(ElectCrsGrossProceedsPage) match {
        case None => form
        case Some(value) => form.fill(value)
      }
      Ok(view(request.fi.FIName, preparedForm, mode))
  }

  def onSubmit(mode: Mode): Action[AnyContent] = (identify andThen getData andThen requireData andThen xmlWithFI).async {
    implicit request =>
          form
            .bindFromRequest()
            .fold(
              formWithErrors => Future.successful(BadRequest(view(request.fi.FIName, formWithErrors, mode))),
              value =>
                for {
                  updatedAnswers <- Future.fromTry(request.userAnswers.set(ElectCrsGrossProceedsPage, value))
                  _              <- sessionRepository.set(updatedAnswers)
                } yield Redirect(navigator.nextPage(ElectCrsGrossProceedsPage, mode, updatedAnswers))
            )
      }
}
