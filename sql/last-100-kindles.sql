select 
	book_title
from 
	book
where
	med_id=2
order by 
	book.book_created_date  desc
limit
	50
