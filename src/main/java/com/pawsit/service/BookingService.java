package com.pawsit.service;

import com.pawsit.common.PageResult;
import com.pawsit.dto.admin.AdminBookingQuery;
import com.pawsit.dto.booking.BookingCreateRequest;
import com.pawsit.dto.booking.BookingQuery;
import com.pawsit.dto.booking.BookingVO;
import com.pawsit.dto.booking.CancelRequest;
import com.pawsit.dto.booking.FeedingRecordRequest;
import com.pawsit.dto.booking.PayRequest;
import com.pawsit.dto.booking.QuoteRequest;
import com.pawsit.dto.booking.QuoteResponse;
import com.pawsit.dto.booking.ReviewQuery;
import com.pawsit.dto.booking.ReviewRequest;
import com.pawsit.dto.booking.ReviewVO;
import com.pawsit.entity.FeedingRecord;

import java.util.List;

public interface BookingService {

    QuoteResponse quote(QuoteRequest request);

    BookingVO create(BookingCreateRequest request);

    PageResult<BookingVO> myPage(BookingQuery query);

    BookingVO myDetail(Long id);

    BookingVO pay(Long id, PayRequest request);

    BookingVO cancel(Long id, CancelRequest request);

    BookingVO confirm(Long id);

    ReviewVO review(Long id, ReviewRequest request);

    List<FeedingRecord> records(Long id);

    PageResult<BookingVO> providerPage(BookingQuery query);

    BookingVO providerDetail(Long id);

    BookingVO accept(Long id);

    BookingVO reject(Long id, CancelRequest request);

    BookingVO checkin(Long id);

    FeedingRecord addRecord(Long id, FeedingRecordRequest request);

    BookingVO complete(Long id);

    PageResult<ReviewVO> publicReviews(ReviewQuery query);

    PageResult<BookingVO> adminPage(AdminBookingQuery query);

    BookingVO adminCancel(Long id, CancelRequest request);

    List<BookingVO> adminList(AdminBookingQuery query);
}
