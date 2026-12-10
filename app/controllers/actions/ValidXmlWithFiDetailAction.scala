/*
 * Copyright 2026 HM Revenue & Customs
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

package controllers.actions

import cats.data.OptionT
import cats.data.OptionT.*
import models.fileDetails.FiId
import models.requests.{DataRequest, ValidXmlDataWithFiDetailRequest}
import models.subscription.SubscriptionId
import pages.ValidXMLPage
import play.api.Logging
import play.api.mvc.Results.Redirect
import play.api.mvc.{ActionRefiner, Result}
import services.FiService
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter

import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

trait ValidXmlWithFiDetailAction extends ActionRefiner[DataRequest, ValidXmlDataWithFiDetailRequest]

class ValidXmlWithFiDetailActionImpl @Inject() (fiService: FiService)(implicit val executionContext: ExecutionContext)
    extends ValidXmlWithFiDetailAction
    with Logging {

  override protected def refine[A](request: DataRequest[A]): Future[Either[Result, ValidXmlDataWithFiDetailRequest[A]]] =
    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)
    (for {
      xmlDetails <- fromOption[Future](request.userAnswers.get(ValidXMLPage))
      fi         <- liftF(fiService.getFi(SubscriptionId(request.fatcaId), FiId(xmlDetails.messageSpecData.sendingCompanyIN)))
    } yield Right(
      ValidXmlDataWithFiDetailRequest(
        request = request.request,
        userId = request.userId,
        userAnswers = request.userAnswers,
        fatcaId = request.fatcaId,
        validXml = xmlDetails,
        fi = fi
      )
    )).getOrElse {
      logger.warn("Could not fetch xml or fi details")
      Left(
        Redirect(controllers.routes.PageUnavailableController.onPageLoad().url)
      )
    }
}
