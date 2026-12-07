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

package models.financialInstitutions

import play.api.libs.json.*

final case class FIDetail(
                           FIID: String,
                           FIName: String,
                           SubscriptionID: String,
                           TINDetails: Option[Seq[TINDetails]],
                           GIIN: Option[String],
                           IsFIUser: Boolean,
                           AddressDetails: AddressDetails,
                           PrimaryContactDetails: Option[ContactDetails],
                           SecondaryContactDetails: Option[ContactDetails]
                         )

object FIDetail {
  implicit val format: OFormat[FIDetail] = Json.format[FIDetail]

}

object AddressDetails {
  implicit val format: OFormat[AddressDetails] = Json.format[AddressDetails]
}

final case class AddressDetails(
  AddressLine1: String,
  AddressLine2: Option[String],
  AddressLine3: Option[String],
  AddressLine4: Option[String],
  CountryCode: Option[String],
  PostalCode: Option[String]
)

final case class ContactDetails(ContactName: String, EmailAddress: String, PhoneNumber: Option[String])

object ContactDetails {
  implicit val format: OFormat[ContactDetails] = Json.format[ContactDetails]
}

enum TINType:
  case UTR, CRN, TURN, OTHER

object TINType {
  private val allValues: Seq[TINType] = TINType.values.toSeq

  private val stringMapping: Map[String, TINType] = allValues
    .map(
      v => v.toString -> v
    )
    .toMap
  private val reverseMapping: Map[TINType, String] = stringMapping.map(_.swap)

  given Format[TINType] = new Format[TINType] {

    override def reads(json: JsValue): JsResult[TINType] = json match {
      case JsString(str) =>
        stringMapping
          .get(str)
          .map(JsSuccess(_))
          .getOrElse(JsError(s"Invalid TINType: $str"))
      case _ => JsError("Invalid TINType")
    }

    override def writes(o: TINType): JsValue =
      JsString(reverseMapping(o))
  }
}

final case class TINDetails(TINType: TINType, TIN: String, IssuedBy: String)

object TINDetails {
  implicit val format: OFormat[TINDetails] = Json.format[TINDetails]
}
